package com.doctorlestrange.billuminati.data.repository

import com.doctorlestrange.billuminati.data.backup.BackupSerializer
import com.doctorlestrange.billuminati.data.local.AppPreferences
import com.doctorlestrange.billuminati.data.local.BilluminatiDao
import com.doctorlestrange.billuminati.data.local.BusinessDefaultsEntity
import com.doctorlestrange.billuminati.data.local.CatalogItemEntity
import com.doctorlestrange.billuminati.data.local.InvoiceEntity
import com.doctorlestrange.billuminati.data.local.PreferencesStore
import com.doctorlestrange.billuminati.domain.engine.BillingEngine
import com.doctorlestrange.billuminati.domain.model.BilluminatiBackup
import com.doctorlestrange.billuminati.domain.model.BusinessDefaults
import com.doctorlestrange.billuminati.domain.model.CatalogItem
import com.doctorlestrange.billuminati.domain.model.Invoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class BilluminatiRepository(
    private val dao: BilluminatiDao,
    private val preferencesStore: PreferencesStore,
    val serializer: BackupSerializer = BackupSerializer()
) {
    /**
     * Caches parsed [Invoice] domain models keyed by entity id so editing 1 invoice out of 100
     * never re-parses the other 99 JSON payloads (which may contain embedded Base64 logos).
     */
    private data class CachedInvoice(val updatedAt: String, val payloadLength: Int, val payloadHash: Int, val invoice: Invoice)
    private val invoiceParseCache = ConcurrentHashMap<String, CachedInvoice>()

    private fun parseEntityCached(entity: InvoiceEntity, fallbackIndex: Int): Invoice? {
        val len = entity.payloadJson.length
        val hash = entity.payloadJson.hashCode()
        val existing = invoiceParseCache[entity.id]
        if (existing != null &&
            existing.updatedAt == entity.updatedAt &&
            existing.payloadLength == len &&
            existing.payloadHash == hash
        ) {
            return existing.invoice
        }
        val parsed = serializer.invoiceFromJson(entity.payloadJson)?.let {
            BillingEngine.normalizeInvoiceRecord(it, fallbackIndex)
        } ?: return null
        invoiceParseCache[entity.id] = CachedInvoice(entity.updatedAt, len, hash, parsed)
        return parsed
    }

    val invoicesFlow: Flow<List<Invoice>> = dao.observeInvoices().map { entities ->
        val activeIds = HashSet<String>(entities.size)
        val parsed = entities.mapIndexedNotNull { idx, entity ->
            activeIds.add(entity.id)
            parseEntityCached(entity, idx)
        }
        if (invoiceParseCache.size > activeIds.size) {
            invoiceParseCache.keys.retainAll(activeIds)
        }
        parsed
    }.flowOn(Dispatchers.Default)

    val catalogFlow: Flow<List<CatalogItem>> = dao.observeCatalog().map { entities ->
        entities.map { entity ->
            CatalogItem(
                id = entity.id,
                name = entity.name,
                skuOrHsn = entity.skuOrHsn,
                packagingType = entity.packagingType,
                unitsPerPackage = 1,
                unitPrice = entity.unitPrice,
                unitPriceInclusive = entity.unitPriceInclusive,
                packagingCostPerPkg = 0.0,
                taxPercent = entity.taxPercent
            )
        }
    }.flowOn(Dispatchers.Default)

    val businessDefaultsFlow: Flow<BusinessDefaults> = dao.observeBusinessDefaults().map { entity ->
        if (entity == null) {
            BusinessDefaults()
        } else {
            BusinessDefaults(
                defaultSeller = serializer.sellerFromJson(entity.sellerJson),
                defaultBank = serializer.bankFromJson(entity.bankJson),
                defaultPdfOptions = serializer.pdfOptionsFromJson(entity.pdfOptionsJson),
                defaultTermsAndConditions = entity.defaultTermsAndConditions
            )
        }
    }.flowOn(Dispatchers.Default)

    val preferencesFlow: Flow<AppPreferences> = preferencesStore.preferencesFlow

    suspend fun getAllInvoicesOnce(): List<Invoice> {
        val entities = dao.getAllInvoicesOnce()
        return withContext(Dispatchers.Default) {
            entities.mapIndexedNotNull { idx, entity ->
                parseEntityCached(entity, idx)
            }
        }
    }

    suspend fun getInvoiceById(id: String): Invoice? {
        val entity = dao.getInvoiceById(id) ?: return null
        return withContext(Dispatchers.Default) {
            parseEntityCached(entity, 0)
        }
    }

    suspend fun getAllCatalogOnce(): List<CatalogItem> {
        val entities = dao.getAllCatalogOnce()
        return withContext(Dispatchers.Default) {
            entities.map { entity ->
                CatalogItem(
                    id = entity.id,
                    name = entity.name,
                    skuOrHsn = entity.skuOrHsn,
                    packagingType = entity.packagingType,
                    unitsPerPackage = 1,
                    unitPrice = entity.unitPrice,
                    unitPriceInclusive = entity.unitPriceInclusive,
                    packagingCostPerPkg = 0.0,
                    taxPercent = entity.taxPercent
                )
            }
        }
    }

    suspend fun getBusinessDefaultsOnce(): BusinessDefaults {
        val entity = dao.getBusinessDefaultsOnce() ?: return BusinessDefaults()
        return withContext(Dispatchers.Default) {
            BusinessDefaults(
                defaultSeller = serializer.sellerFromJson(entity.sellerJson),
                defaultBank = serializer.bankFromJson(entity.bankJson),
                defaultPdfOptions = serializer.pdfOptionsFromJson(entity.pdfOptionsJson),
                defaultTermsAndConditions = entity.defaultTermsAndConditions
            )
        }
    }

    suspend fun saveInvoice(invoice: Invoice) {
        val entity = withContext(Dispatchers.Default) {
            BillingEngine.normalizeInvoiceRecord(invoice).toEntity()
        }
        dao.upsertInvoice(entity)
    }

    suspend fun saveInvoices(invoices: List<Invoice>) {
        val entities = withContext(Dispatchers.Default) {
            invoices.mapIndexed { idx, inv ->
                BillingEngine.normalizeInvoiceRecord(inv, idx).toEntity()
            }
        }
        dao.upsertInvoices(entities)
    }

    suspend fun deleteInvoice(id: String) {
        invoiceParseCache.remove(id)
        dao.deleteInvoiceById(id)
    }

    suspend fun saveCatalogItem(item: CatalogItem) {
        val entity = withContext(Dispatchers.Default) {
            BillingEngine.normalizeCatalogItem(item).toEntity()
        }
        dao.upsertCatalogItem(entity)
    }

    suspend fun deleteCatalogItem(id: String) {
        dao.deleteCatalogItemById(id)
    }

    suspend fun saveBusinessDefaults(defaults: BusinessDefaults) {
        val entity = withContext(Dispatchers.Default) { defaults.toEntity() }
        dao.upsertBusinessDefaults(entity)
    }

    suspend fun importBackup(
        backup: BilluminatiBackup,
        replaceExisting: Boolean,
        currentDefaults: BusinessDefaults
    ) {
        val (normalizedInvoices, defaultsEntity, catalogEntities) = withContext(Dispatchers.Default) {
            val invEntities = backup.invoices.mapIndexed { idx, inv ->
                BillingEngine.normalizeInvoiceRecord(inv, idx).toEntity()
            }
            val updatedDefaults = BusinessDefaults(
                defaultSeller = backup.defaultSeller ?: currentDefaults.defaultSeller,
                defaultBank = backup.defaultBank ?: currentDefaults.defaultBank,
                defaultPdfOptions = backup.defaultPdfOptions ?: currentDefaults.defaultPdfOptions,
                defaultTermsAndConditions = backup.defaultTermsAndConditions ?: currentDefaults.defaultTermsAndConditions
            )
            val catEntities = backup.catalog?.mapIndexed { idx, item ->
                BillingEngine.normalizeCatalogItem(item, idx).toEntity()
            }
            Triple(invEntities, updatedDefaults.toEntity(), catEntities)
        }

        dao.importBackupAtomic(
            replaceExisting = replaceExisting,
            invoices = normalizedInvoices,
            defaults = defaultsEntity,
            catalog = catalogEntities
        )
    }

    private fun BusinessDefaults.toEntity(): BusinessDefaultsEntity = BusinessDefaultsEntity(
        id = 1,
        sellerJson = serializer.sellerToJson(defaultSeller),
        bankJson = serializer.bankToJson(defaultBank),
        pdfOptionsJson = serializer.pdfOptionsToJson(defaultPdfOptions),
        defaultTermsAndConditions = defaultTermsAndConditions
    )

    suspend fun setDarkTheme(isDark: Boolean) = preferencesStore.setDarkTheme(isDark)
    suspend fun toggleDarkTheme() = preferencesStore.toggleDarkTheme()
    suspend fun markWelcomeSeen() = preferencesStore.markWelcomeSeen()

    private fun Invoice.toEntity(): InvoiceEntity = InvoiceEntity(
        id = id,
        invoiceNumber = invoiceNumber,
        issueDate = issueDate,
        status = status,
        updatedAt = updatedAt,
        payloadJson = serializer.invoiceToJson(this)
    )

    private fun CatalogItem.toEntity(): CatalogItemEntity = CatalogItemEntity(
        id = id,
        name = name,
        skuOrHsn = skuOrHsn,
        packagingType = packagingType,
        unitPrice = unitPrice,
        unitPriceInclusive = unitPriceInclusive,
        taxPercent = taxPercent
    )
}

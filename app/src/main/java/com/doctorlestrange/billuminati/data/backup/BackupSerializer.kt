package com.doctorlestrange.billuminati.data.backup

import com.doctorlestrange.billuminati.domain.engine.BillingEngine
import com.doctorlestrange.billuminati.domain.model.BankDetails
import com.doctorlestrange.billuminati.domain.model.BilluminatiBackup
import com.doctorlestrange.billuminati.domain.model.BusinessDefaults
import com.doctorlestrange.billuminati.domain.model.CatalogItem
import com.doctorlestrange.billuminati.domain.model.Invoice
import com.doctorlestrange.billuminati.domain.model.PartyDetails
import com.doctorlestrange.billuminati.domain.model.PdfPageOptions
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

sealed class BackupParseResult {
    data class Success(val backup: BilluminatiBackup) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}

class BackupSerializer {
    private val moshi: Moshi = Moshi.Builder().build()

    private val anyAdapter = moshi.adapter<Any>(Any::class.java)
    private val invoiceAdapter = moshi.adapter(Invoice::class.java)
    private val backupAdapter = moshi.adapter(BilluminatiBackup::class.java).indent("  ")
    private val sellerAdapter = moshi.adapter(PartyDetails::class.java)
    private val bankAdapter = moshi.adapter(BankDetails::class.java)
    private val pdfOptsAdapter = moshi.adapter(PdfPageOptions::class.java)
    private val invoiceListAdapter = moshi.adapter<List<Invoice>>(
        Types.newParameterizedType(List::class.java, Invoice::class.java)
    )

    fun invoiceToJson(invoice: Invoice): String = invoiceAdapter.toJson(invoice)

    fun invoiceFromJson(json: String): Invoice? = try {
        invoiceAdapter.fromJson(json)
    } catch (_: Exception) {
        null
    }

    fun sellerToJson(seller: PartyDetails): String = sellerAdapter.toJson(seller)
    fun sellerFromJson(json: String): PartyDetails = try {
        sellerAdapter.fromJson(json) ?: PartyDetails()
    } catch (_: Exception) {
        PartyDetails()
    }

    fun bankToJson(bank: BankDetails): String = bankAdapter.toJson(bank)
    fun bankFromJson(json: String): BankDetails = try {
        bankAdapter.fromJson(json) ?: BankDetails()
    } catch (_: Exception) {
        BankDetails()
    }

    fun pdfOptionsToJson(opts: PdfPageOptions): String = pdfOptsAdapter.toJson(opts)
    fun pdfOptionsFromJson(json: String): PdfPageOptions = try {
        pdfOptsAdapter.fromJson(json) ?: PdfPageOptions()
    } catch (_: Exception) {
        PdfPageOptions()
    }

    fun exportBackupJson(
        invoices: List<Invoice>,
        defaults: BusinessDefaults,
        catalog: List<CatalogItem>
    ): String {
        val payload = BilluminatiBackup(
            version = 2,
            exportedAt = BillingEngine.nowIsoTimestamp(),
            app = "Billuminati",
            invoices = invoices,
            defaultSeller = defaults.defaultSeller,
            defaultBank = defaults.defaultBank,
            defaultPdfOptions = defaults.defaultPdfOptions,
            defaultTermsAndConditions = defaults.defaultTermsAndConditions,
            catalog = catalog
        )
        return backupAdapter.toJson(payload)
    }

    /**
     * Validates and parses JSON matching Billuminati Web's flexible import contract:
     * 1) Full backup object { "invoices": [...], ... }
     * 2) Raw JSON array of invoices [...]
     * 3) Single invoice JSON object { "invoiceNumber": "...", "items": [...] }
     */
    fun validateAndParseBackupJson(rawJson: String): BackupParseResult {
        if (rawJson.length > MAX_BACKUP_CHARS) {
            return BackupParseResult.Error("Backup file exceeds the 25 MB safety limit.")
        }
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return BackupParseResult.Error("JSON content is empty.")
        }

        return try {
            val rawRoot = anyAdapter.fromJson(trimmed)
                ?: return BackupParseResult.Error("JSON file does not contain a valid object or array.")
            val root = stripNullEntries(rawRoot)
                ?: return BackupParseResult.Error("JSON file does not contain a valid object or array.")

            when (root) {
                is List<*> -> {
                    validateRawInvoiceList(root)?.let { return BackupParseResult.Error(it) }
                    applyMissingTaxSplitDefaultsToInvoices(root)
                    val invoices = invoiceListAdapter.fromJsonValue(root)
                        ?: return BackupParseResult.Error("Could not decode invoices array.")
                    BackupParseResult.Success(
                        BilluminatiBackup(
                            invoices = deduplicateInvoices(
                                invoices.mapIndexed { idx, inv ->
                                    BillingEngine.normalizeInvoiceRecord(inv, idx)
                                }
                            )
                        )
                    )
                }
                is Map<*, *> -> {
                    val rawInvoices = root["invoices"]
                    when {
                        rawInvoices is List<*> -> {
                            validateRawInvoiceList(rawInvoices)?.let { return BackupParseResult.Error(it) }
                            applyMissingTaxSplitDefaultsToInvoices(rawInvoices)
                            (root["catalog"] as? List<*>)?.forEach { rawCat ->
                                @Suppress("UNCHECKED_CAST")
                                val catMap = rawCat as? MutableMap<Any?, Any?> ?: return@forEach
                                if (catMap["id"] !is String) catMap["id"] = ""
                                if (catMap["name"] !is String) catMap["name"] = "Catalog Item"
                            }
                            val parsedBackup = backupAdapter.fromJsonValue(root)
                                ?: return BackupParseResult.Error("Could not decode Billuminati backup.")
                            BackupParseResult.Success(
                                parsedBackup.copy(
                                    invoices = deduplicateInvoices(
                                        parsedBackup.invoices.mapIndexed { idx, inv ->
                                            BillingEngine.normalizeInvoiceRecord(inv, idx)
                                        }
                                    ),
                                    catalog = parsedBackup.catalog?.let { rawCat ->
                                        deduplicateCatalog(
                                            rawCat.mapIndexed { idx, cat ->
                                                BillingEngine.normalizeCatalogItem(cat, idx)
                                            }
                                        )
                                    }
                                )
                            )
                        }
                        root["invoiceNumber"] is String && root["items"] is List<*> -> {
                            val invNumber = root["invoiceNumber"] as String
                            if (invNumber.isBlank()) {
                                return BackupParseResult.Error("Invoice is missing a valid invoiceNumber.")
                            }
                            applyMissingTaxSplitDefaultsToInvoices(listOf(root))
                            val single = invoiceAdapter.fromJsonValue(root)
                                ?: return BackupParseResult.Error("Could not decode invoice object.")
                            BackupParseResult.Success(
                                BilluminatiBackup(
                                    invoices = listOf(BillingEngine.normalizeInvoiceRecord(single, 0))
                                )
                            )
                        }
                        else -> BackupParseResult.Error(
                            "JSON file does not contain a valid \"invoices\" array or invoice object."
                        )
                    }
                }
                else -> BackupParseResult.Error("JSON must be an object or array.")
            }
        } catch (e: Exception) {
            BackupParseResult.Error("Invalid JSON syntax: ${e.message ?: "Unable to parse."}")
        }
    }

    /**
     * Recursively removes explicit JSON `null` values from objects and arrays so Moshi's generated
     * Kotlin adapters fall back to Kotlin default values instead of throwing JsonDataException
     * on real-world web exports that contain `null` fields (e.g. `"notes": null`).
     */
    private fun stripNullEntries(value: Any?): Any? = when (value) {
        null -> null
        is Map<*, *> -> {
            val cleaned = LinkedHashMap<Any?, Any?>()
            for ((k, v) in value) {
                if (v != null) {
                    val sanitized = stripNullEntries(v)
                    if (sanitized != null) {
                        cleaned[k] = sanitized
                    }
                }
            }
            cleaned
        }
        is List<*> -> value.mapNotNull { stripNullEntries(it) }
        else -> value
    }

    /**
     * When importing web/partial JSON items that specify `taxPercent` (e.g. 5%, 12%, 0%) while
     * omitting `cgstPercent` / `sgstPercent` / `igstPercent`, Moshi would otherwise populate
     * Kotlin's 9/9/18 default values and silently overwrite the item's GST slab to 18%.
     */
    @Suppress("UNCHECKED_CAST")
    private fun applyMissingTaxSplitDefaultsToInvoices(invoices: List<*>) {
        for (rawInv in invoices) {
            val invMap = rawInv as? MutableMap<Any?, Any?> ?: continue
            if (invMap["id"] !is String) {
                invMap["id"] = ""
            }
            val items = invMap["items"] as? List<*> ?: continue
            for (rawItem in items) {
                val itemMap = rawItem as? MutableMap<Any?, Any?> ?: continue
                if (itemMap["id"] !is String) {
                    itemMap["id"] = ""
                }
                val taxNum = (itemMap["taxPercent"] as? Number)?.toDouble() ?: continue
                if (!taxNum.isFinite()) continue
                val safeTax = taxNum.coerceIn(0.0, 100.0)
                val half = BillingEngine.roundCurrency(safeTax / 2.0)
                val otherHalf = BillingEngine.roundCurrency(safeTax - half)

                val hasCgst = itemMap.containsKey("cgstPercent")
                val hasSgst = itemMap.containsKey("sgstPercent")
                if (!hasCgst && !hasSgst) {
                    itemMap["cgstPercent"] = half
                    itemMap["sgstPercent"] = otherHalf
                } else if (!hasCgst) {
                    val sgst = (itemMap["sgstPercent"] as? Number)?.toDouble() ?: otherHalf
                    itemMap["cgstPercent"] = BillingEngine.roundCurrency((safeTax - sgst).coerceIn(0.0, 100.0))
                } else if (!hasSgst) {
                    val cgst = (itemMap["cgstPercent"] as? Number)?.toDouble() ?: half
                    itemMap["sgstPercent"] = BillingEngine.roundCurrency((safeTax - cgst).coerceIn(0.0, 100.0))
                }
                if (!itemMap.containsKey("igstPercent")) {
                    itemMap["igstPercent"] = safeTax
                }
            }
        }
    }

    private fun deduplicateInvoices(invoices: List<Invoice>): List<Invoice> {
        val seenIds = HashSet<String>()
        return invoices.map { inv ->
            var id = inv.id
            var suffix = 1
            while (!seenIds.add(id)) {
                id = "${inv.id}-$suffix"
                suffix++
            }
            if (id == inv.id) inv else inv.copy(id = id)
        }
    }

    private fun deduplicateCatalog(items: List<CatalogItem>): List<CatalogItem> {
        val seenIds = HashSet<String>()
        return items.map { item ->
            var id = item.id
            var suffix = 1
            while (!seenIds.add(id)) {
                id = "${item.id}-$suffix"
                suffix++
            }
            if (id == item.id) item else item.copy(id = id)
        }
    }

    private fun validateRawInvoiceList(list: List<*>): String? {
        for (i in list.indices) {
            val entry = list[i] as? Map<*, *>
                ?: return "Entry at index $i is not a JSON object."
            val num = entry["invoiceNumber"] as? String
            if (num.isNullOrBlank()) {
                return "Invoice at index $i is missing a valid invoiceNumber."
            }
            if (entry["items"] !is List<*>) {
                return "Invoice \"$num\" is missing a line items array."
            }
        }
        return null
    }

    companion object {
        private const val MAX_BACKUP_CHARS = 25 * 1024 * 1024
    }
}

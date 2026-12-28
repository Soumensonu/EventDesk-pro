package com.example.core.database.proof

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SignatureRefType {
    const val CHALLAN = "CHALLAN"
    const val QUOTE = "QUOTE"
    const val INVOICE = "INVOICE"
}

object ProofRefType {
    const val CHALLAN_DISPATCH = "CHALLAN_DISPATCH"
    const val CHALLAN_RETURN = "CHALLAN_RETURN"
    const val VENDOR_IN = "VENDOR_IN"
    const val VENDOR_RETURN = "VENDOR_RETURN"
    const val MAINTENANCE = "MAINTENANCE"

    fun forChallanType(challanType: String): String = when (challanType) {
        "VENDOR_IN" -> VENDOR_IN
        "VENDOR_RETURN" -> VENDOR_RETURN
        "OWN_RETURN" -> CHALLAN_RETURN
        else -> CHALLAN_DISPATCH
    }
}

object ProofPhase {
    const val BEFORE = "BEFORE"
    const val AFTER = "AFTER"
}

val SIGNER_ROLES = listOf("Client", "Vendor", "Storekeeper", "Supervisor")

@Entity(
    tableName = "document_signatures",
    indices = [
        Index(value = ["refType", "refId"])
    ]
)
data class DocumentSignatureEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean = false,
    val refType: String,
    val refId: String,
    val signerRole: String,
    val signerName: String,
    val imagePath: String,
    val signedAt: Long,
    val notes: String? = null
)

@Entity(
    tableName = "proof_photos",
    indices = [
        Index(value = ["refType", "refId"])
    ]
)
data class ProofPhotoEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean = false,
    val refType: String,
    val refId: String,
    val phase: String,
    val imagePath: String,
    val caption: String? = null,
    val capturedBy: String,
    val capturedAt: Long
)

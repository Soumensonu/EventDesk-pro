package com.example.feature.proof

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofPhotoEntity
import com.example.core.database.proof.ProofRefType
import com.example.core.database.proof.ProofRepository
import com.example.core.database.proof.SignatureRefType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProofDataState(
    val signatures: List<DocumentSignatureEntity> = emptyList(),
    val photos: List<ProofPhotoEntity> = emptyList()
) {
    fun signaturesFor(refType: String, refId: String): List<DocumentSignatureEntity> =
        signatures.filter { it.refType == refType && it.refId == refId }

    fun latestClientSignatureForQuote(leadId: String): DocumentSignatureEntity? =
        signatures.firstOrNull {
            it.refType == SignatureRefType.QUOTE &&
                it.refId == leadId &&
                it.signerRole.equals("Client", ignoreCase = true)
        } ?: signatures.firstOrNull {
            it.refType == SignatureRefType.QUOTE && it.refId == leadId
        }

    fun photosFor(refType: String, refId: String, phase: String? = null): List<ProofPhotoEntity> =
        photos.filter {
            it.refType == refType && it.refId == refId && (phase == null || it.phase == phase)
        }

    fun allChallanPhotos(challanId: String): List<ProofPhotoEntity> =
        photos.filter {
            it.refId == challanId && it.refType in setOf(
                ProofRefType.CHALLAN_DISPATCH,
                ProofRefType.CHALLAN_RETURN,
                ProofRefType.VENDOR_IN,
                ProofRefType.VENDOR_RETURN
            )
        }
}

class ProofViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProofRepository(application)

    val state: StateFlow<ProofDataState> = combine(
        repository.allSignatures,
        repository.allPhotos
    ) { sigs, photos ->
        ProofDataState(signatures = sigs, photos = photos)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProofDataState()
    )

    fun saveSignature(
        refType: String,
        refId: String,
        signerRole: String,
        signerName: String,
        bitmap: Bitmap,
        notes: String? = null,
        replaceExistingId: String? = null,
        actor: String,
        onComplete: (DocumentSignatureEntity?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = runCatching {
                repository.saveSignature(
                    refType = refType,
                    refId = refId,
                    signerRole = signerRole,
                    signerName = signerName,
                    bitmap = bitmap,
                    notes = notes,
                    replaceExistingId = replaceExistingId,
                    actor = actor
                )
            }.getOrNull()
            onComplete(saved)
        }
    }

    fun deleteSignature(id: String, actor: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.deleteSignature(id, actor) }
            onComplete()
        }
    }

    fun saveProofPhoto(
        sourceUri: Uri,
        refType: String,
        refId: String,
        phase: String,
        caption: String? = null,
        actor: String,
        onComplete: (ProofPhotoEntity?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = runCatching {
                repository.saveProofPhoto(
                    sourceUri = sourceUri,
                    refType = refType,
                    refId = refId,
                    phase = phase,
                    caption = caption,
                    actor = actor
                )
            }.getOrNull()
            onComplete(saved)
        }
    }

    fun deleteProofPhoto(id: String, actor: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.deleteProofPhoto(id, actor) }
            onComplete()
        }
    }
}

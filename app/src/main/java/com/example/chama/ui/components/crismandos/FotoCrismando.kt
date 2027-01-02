package com.example.chama.ui.components.crismandos

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.chama.data.entity.Crismando
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.utils.FileUtils
import java.io.File

/** O que dá para fazer com a foto do crismando. */
class AcoesFoto(
    val tirarFoto: () -> Unit,
    val escolherDaGaleria: () -> Unit,
    val remover: () -> Unit
)

/** Prepara câmera, galeria e recorte; a foto escolhida ou removida chega por [onAtualizar]. */
@Composable
fun rememberAcoesFoto(crismando: Crismando, onAtualizar: (Crismando) -> Unit): AcoesFoto {
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val caminhoPermanente = FileUtils.salvarFoto(
                context = context,
                uriOrigem = uri,
                nome = crismando.nome,
                dataNascimento = crismando.dataNascimento
            )
            if (caminhoPermanente != null) {
                onAtualizar(crismando.copy(fotoUrl = caminhoPermanente))
            }
        }
    }

    val cropImageLauncher = rememberLauncherForActivityResult(
        contract = CropImageContract()
    ) { result: CropImageView.CropResult ->
        if (result.isSuccessful) {
            val uriCortada: Uri? = result.uriContent ?: result.getUriFilePath(context, true)?.let { Uri.parse(it) }
            uriCortada?.let { uri ->
                val caminhoPermanente = FileUtils.salvarFoto(
                    context = context,
                    uriOrigem = uri,
                    nome = crismando.nome,
                    dataNascimento = crismando.dataNascimento
                )
                if (caminhoPermanente != null) {
                    onAtualizar(crismando.copy(fotoUrl = caminhoPermanente))
                }
            }
        }
    }

    fun iniciarRecorte(apenasCamera: Boolean = false, apenasGaleria: Boolean = false) {
        cropImageLauncher.launch(
            CropImageContractOptions(
                uri = null,
                cropImageOptions = CropImageOptions(
                    cropShape = CropImageView.CropShape.OVAL,
                    fixAspectRatio = true,
                    aspectRatioX = 1,
                    aspectRatioY = 1,
                    guidelines = CropImageView.Guidelines.ON,
                    outputCompressFormat = Bitmap.CompressFormat.JPEG,
                    outputCompressQuality = 90,
                    imageSourceIncludeCamera = !apenasGaleria,
                    imageSourceIncludeGallery = !apenasCamera
                )
            )
        )
    }

    fun remover() {
        // Se o arquivo não puder ser apagado, a ficha fica sem foto do mesmo jeito
        val _ = runCatching {
            val fotoUrl = crismando.fotoUrl
            if (fotoUrl != null) {
                val uri = Uri.parse(fotoUrl)
                if (uri.scheme == "content") {
                    context.contentResolver.delete(uri, null, null)
                } else {
                    val file = File(fotoUrl)
                    if (file.exists()) file.delete()
                }
            }
        }
        onAtualizar(crismando.copy(fotoUrl = null))
    }

    return AcoesFoto(
        tirarFoto = { iniciarRecorte(apenasCamera = true) },
        escolherDaGaleria = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        remover = ::remover
    )
}

@Composable
fun AvatarCrismando(crismando: Crismando, corDestaque: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(135.dp)
            .clip(CircleShape)
            .background(corDestaque.copy(alpha = 0.2f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!crismando.fotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = crismando.fotoUrl,
                contentDescription = "Foto de ${crismando.nome}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(68.dp)
            )
        }
    }
}

/** Foto em tela cheia sobre a ficha. Tocar fora dela fecha. */
@Composable
fun FotoAmpliada(crismando: Crismando, onFechar: () -> Unit, onTrocar: () -> Unit, onRemover: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onFechar() })
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = crismando.fotoUrl,
            contentDescription = "Foto ampliada de ${crismando.nome}",
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { })
                },
            contentScale = ContentScale.Crop
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { })
                }
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BotaoContorno(
                onClick = onTrocar,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                corFundo = Color.DarkGray.copy(alpha = 0.6f),
                corConteudo = Color.White
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Trocar")
            }

            BotaoContorno(
                onClick = onRemover,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                corFundo = Color.DarkGray.copy(alpha = 0.6f),
                corConteudo = Color.Red
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remover")
            }
        }
    }
}

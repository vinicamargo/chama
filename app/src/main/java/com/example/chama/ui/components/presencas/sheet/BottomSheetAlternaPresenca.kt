package com.example.chama.ui.components.presencas.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.ui.components.common.BotaoContorno
import com.example.chama.ui.theme.AmareloJustificada
import com.example.chama.ui.theme.LaranjaPendencia
import com.example.chama.ui.theme.VerdePresenca
import com.example.chama.ui.theme.VermelhoFalta
import com.example.chama.ui.theme.sucesso

@Composable
fun BottomSheetAlternaPresenca(
    statusAtual: StatusPresenca,
    nome: String?,
    onEscolherStatus: (StatusPresenca) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corStatus = when (statusAtual) {
        StatusPresenca.PRESENTE -> MaterialTheme.colorScheme.sucesso
        StatusPresenca.JUSTIFICADO -> LaranjaPendencia
        StatusPresenca.NAO_INSCRITO -> MaterialTheme.colorScheme.onSurfaceVariant
        StatusPresenca.FALTA -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .imePadding(),
        elevation = CardDefaults.cardElevation(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status Atual: ${statusAtual.descricao}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = corStatus
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = nome ?: "Crismando selecionado",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (statusAtual == StatusPresenca.PRESENTE) {
                    // Se já está presente, apenas a opção de falta é exibida
                    Button(
                        onClick = { onEscolherStatus(StatusPresenca.FALTA) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VermelhoFalta,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Marcar Falta")
                    }
                } else {
                    // Se estiver ausente/desmarcado, permite marcar presença ou justificar
                    Button(
                        onClick = { onEscolherStatus(StatusPresenca.PRESENTE) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VerdePresenca,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Confirmar Presença")
                    }

                    if (statusAtual != StatusPresenca.JUSTIFICADO) {
                        Button(
                            onClick = { onEscolherStatus(StatusPresenca.JUSTIFICADO) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmareloJustificada,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                            Text("Registrar Falta Justificada")
                        }
                    }
                }

                BotaoContorno(
                    onClick = onCancelar,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancelar")
                }
            }
        }
    }
}
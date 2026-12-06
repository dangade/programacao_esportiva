package br.com.esportesnatv.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.BuildConfig
import br.com.esportesnatv.ui.theme.LocalEsportesColors

private enum class LegalSheetType {
    ABOUT,
    TERMS,
    CONTACT
}

private const val WEB_APP_URL = "https://progesportiva.com/"
private const val GITHUB_ISSUES_URL = "https://github.com/dangade/programacao_esportiva/issues"

/**
 * Seção "Sobre e Aviso Legal" exibida na aba de Alertas e Preferências,
 * com folhas modais para Sobre, Termos de Uso e Privacidade, e Contato/Suporte.
 */
@Composable
fun AboutAndLegalSectionCard(modifier: Modifier = Modifier) {
    val colors = LocalEsportesColors.current
    var activeSheet by remember { mutableStateOf<LegalSheetType?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sobre e Aviso Legal",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.surfaceElevated
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LegalLinkRow(
                    icon = Icons.Rounded.Info,
                    title = "Sobre o Esportes na TV",
                    subtitle = "Modalidades cobertas, recursos e aviso informativo",
                    onClick = { activeSheet = LegalSheetType.ABOUT }
                )
                HorizontalDivider(color = colors.line.copy(alpha = 0.7f))
                LegalLinkRow(
                    icon = Icons.Rounded.Gavel,
                    title = "Termos de Uso e Privacidade",
                    subtitle = "Natureza do serviço, marcas e armazenamento local",
                    onClick = { activeSheet = LegalSheetType.TERMS }
                )
                HorizontalDivider(color = colors.line.copy(alpha = 0.7f))
                LegalLinkRow(
                    icon = Icons.Rounded.HelpOutline,
                    title = "Contato e Suporte",
                    subtitle = "Sugestões, correções e versão web",
                    onClick = { activeSheet = LegalSheetType.CONTACT }
                )
            }
        }

        Text(
            text = "Guia informativo de programação esportiva — não hospeda nem transmite sinais de vídeo.",
            color = colors.textMuted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    activeSheet?.let { sheetType ->
        LegalInfoModalSheet(
            type = sheetType,
            onDismiss = { activeSheet = null }
        )
    }
}

@Composable
private fun LegalLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalEsportesColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.brandStrong,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 11.5.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalInfoModalSheet(
    type: LegalSheetType,
    onDismiss: () -> Unit
) {
    val colors = LocalEsportesColors.current
    val context = LocalContext.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (type) {
                LegalSheetType.ABOUT -> {
                    Text(
                        text = "Sobre o Esportes na TV",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LegalParagraph(
                        "O Esportes na TV é um guia gratuito e atualizado diariamente que reúne em um só lugar a programação esportiva exibida no Brasil, indicando horários (horário de Brasília) e onde assistir em canais oficiais de TV aberta, TV fechada, YouTube Brasil e streaming."
                    )
                    LegalSubheading("Modalidades cobertas")
                    LegalParagraph(
                        "Futebol (masculino e feminino), vôlei, basquete (NBB e NBA), automobilismo (Fórmula 1, Fórmula 2, Stock Car e motovelocidade), futsal, vôlei de praia, futevôlei, lutas (UFC, boxe e judô), tênis (ATP e WTA), futebol americano, hóquei (NHL), natação, tênis de mesa, skate, golfe e outras modalidades transmitidas no país."
                    )
                    LegalSubheading("Aviso importante")
                    LegalParagraph(
                        "Este aplicativo atua exclusivamente como guia informativo de programação esportiva. O Esportes na TV não hospeda, transmite, retransmite nem comercializa sinais de áudio ou vídeo. Todas as transmissões são de responsabilidade das emissoras e plataformas oficiais detentoras dos respectivos direitos."
                    )
                    OutlinedButton(
                        onClick = { openUrl(WEB_APP_URL) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Acessar versão Web (progesportiva.com)", fontWeight = FontWeight.SemiBold)
                    }
                }

                LegalSheetType.TERMS -> {
                    Text(
                        text = "Termos de Uso e Privacidade",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LegalSubheading("1. Natureza do serviço")
                    LegalParagraph(
                        "O Esportes na TV é um guia informativo gratuito que consolida horários, resultados e emissoras oficiais de eventos esportivos exibidos no Brasil a partir de fontes públicas. O aplicativo não realiza streaming, retransmissão ou incorporação de sinais de TV."
                    )
                    LegalSubheading("2. Exatidão das informações")
                    LegalParagraph(
                        "Horários e canais estão sujeitos a alterações de última hora pelas emissoras e organizadores das competições. Embora a programação seja atualizada periodicamente, não garantimos ausência de divergências pontuais."
                    )
                    LegalSubheading("3. Direitos autorais e marcas")
                    LegalParagraph(
                        "Nomes de clubes, competições, emissoras, escudos e marcas mencionadas pertencem aos seus respectivos proprietários e são utilizados exclusivamente para identificação informativa dos eventos."
                    )
                    LegalSubheading("4. Privacidade e armazenamento local")
                    LegalParagraph(
                        "O aplicativo não exige cadastro e não coleta dados pessoais identificáveis. Preferências como tema claro/escuro, esportes e canais filtrados, grupos fixados e alertas de lembrete ficam salvos apenas localmente no seu aparelho."
                    )
                    LegalParagraph(
                        "A permissão de notificações do Android é opcional e utilizada exclusivamente para disparar os lembretes de jogos que você mesmo ativar."
                    )
                }

                LegalSheetType.CONTACT -> {
                    Text(
                        text = "Contato e Suporte",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LegalParagraph(
                        "Encontrou algum erro no aplicativo, problema de carregamento ou tem uma sugestão de melhoria para o Esportes na TV?"
                    )
                    LegalParagraph(
                        "O canal oficial para sugestões, correções e relatos técnicos é a página de issues do projeto no GitHub:"
                    )
                    Button(
                        onClick = { openUrl(GITHUB_ISSUES_URL) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brand,
                            contentColor = colors.onBrand
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Abrir relato ou sugestão no GitHub", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { openUrl(WEB_APP_URL) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Abrir versão Web (progesportiva.com)", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Lembrete: o Esportes na TV é apenas um guia informativo de horários e emissoras. Questões relacionadas ao sinal, assinatura ou transmissão de partidas devem ser tratadas diretamente com o canal ou serviço oficial.",
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun LegalSubheading(text: String) {
    val colors = LocalEsportesColors.current
    Text(
        text = text,
        color = colors.brandStrong,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun LegalParagraph(text: String) {
    val colors = LocalEsportesColors.current
    Text(
        text = text,
        color = colors.textPrimary.copy(alpha = 0.9f),
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    )
}

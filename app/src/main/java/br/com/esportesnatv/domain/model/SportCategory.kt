package br.com.esportesnatv.domain.model

import androidx.compose.ui.graphics.Color
import java.text.Normalizer

enum class SportCategory(
    val displayName: String,
    val emoji: String,
    val accentColorHex: Long,
    val estimatedDurationMinutes: Long
) {
    FUTEBOL("Futebol", "⚽", 0xFF00C164, 120),
    VOLEI("Vôlei", "🏐", 0xFFFACC15, 120),
    BASQUETE("Basquete", "🏀", 0xFFF97316, 135),
    MOTOR("Motor", "🏎️", 0xFFEF4444, 120),
    FUTSAL("Futsal", "🥅", 0xFF22C55E, 90),
    VOLEI_DE_PRAIA("Vôlei de Praia", "🏖️", 0xFFEAB308, 75),
    FUTEVOLEI("Futevôlei", "🌴", 0xFF14B8A6, 75),
    LUTAS("Lutas", "🥊", 0xFFE11D48, 180),
    TENIS("Tênis", "🎾", 0xFFA3E635, 150),
    FUTEBOL_AMERICANO("Futebol Americano", "🏈", 0xFFD97706, 200),
    HOQUEI("Hóquei", "🏒", 0xFF38BDF8, 150),
    NATACAO("Natação", "🏊", 0xFF06B6D4, 90),
    TENIS_DE_MESA("Tênis de Mesa", "🏓", 0xFF3B82F6, 90),
    SKATE("Skate", "🛹", 0xFFA855F7, 120),
    GOLFE("Golfe", "⛳", 0xFF10B981, 240),
    OUTROS("Outros Esportes", "🏅", 0xFF8B5CF6, 120);

    val accentColor: Color
        get() = Color(accentColorHex)

    companion object {
        private fun normalize(text: String): String {
            val nfd = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
        }

        fun fromRaw(modality: String, eventTitle: String = ""): SportCategory {
            val normTitle = normalize(eventTitle)
            if (normTitle.contains("formula 1") ||
                normTitle.contains("formula 2") ||
                normTitle.contains("formula 3") ||
                Regex("\\bf1\\b").containsMatchIn(normTitle)
            ) {
                return MOTOR
            }

            return when (normalize(modality)) {
                "futebol" -> FUTEBOL
                "volei", "voleibol" -> VOLEI
                "basquete", "basquetebol" -> BASQUETE
                "formula 1", "f1", "motor", "automobilismo", "motovelocidade" -> MOTOR
                "futsal" -> FUTSAL
                "volei de praia" -> VOLEI_DE_PRAIA
                "futevolei" -> FUTEVOLEI
                "lutas", "mma", "ufc", "boxe", "judo" -> LUTAS
                "tenis" -> TENIS
                "futebol americano" -> FUTEBOL_AMERICANO
                "hoquei" -> HOQUEI
                "natacao" -> NATACAO
                "tenis de mesa" -> TENIS_DE_MESA
                "skate" -> SKATE
                "golfe" -> GOLFE
                else -> OUTROS
            }
        }

        fun fromKey(name: String): SportCategory {
            if (name == "FORMULA_1") return MOTOR
            return entries.firstOrNull { it.name == name } ?: OUTROS
        }
    }
}

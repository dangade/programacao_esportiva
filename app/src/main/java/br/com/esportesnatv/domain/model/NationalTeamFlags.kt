package br.com.esportesnatv.domain.model

import java.text.Normalizer

object NationalTeamFlags {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val suffixRegex = Regex("\\s*(?:\\([fm]\\)|\\b(?:fem\\.?|masc\\.?|sub-?\\d+|u-?\\d+|s\\d+|f|m)\\b)\\s*$", RegexOption.IGNORE_CASE)
    private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")

    private val flags = mapOf(
        "brasil" to "🇧🇷", "brazil" to "🇧🇷",
        "argentina" to "🇦🇷",
        "uruguai" to "🇺🇾", "uruguay" to "🇺🇾",
        "paraguai" to "🇵🇾", "paraguay" to "🇵🇾",
        "colombia" to "🇨🇴",
        "chile" to "🇨🇱",
        "peru" to "🇵🇪",
        "equador" to "🇪🇨", "ecuador" to "🇪🇨",
        "venezuela" to "🇻🇪",
        "bolivia" to "🇧🇴",
        "japao" to "🇯🇵", "japan" to "🇯🇵",
        "alemanha" to "🇩🇪", "germany" to "🇩🇪",
        "espanha" to "🇪🇸", "spain" to "🇪🇸",
        "franca" to "🇫🇷", "france" to "🇫🇷",
        "italia" to "🇮🇹", "italy" to "🇮🇹",
        "portugal" to "🇵🇹",
        "inglaterra" to "🏴󠁧󠁢󠁥󠁮󠁧󠁿", "england" to "🏴󠁧󠁢󠁥󠁮󠁧󠁿",
        "escocia" to "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "scotland" to "🏴󠁧󠁢󠁳󠁣󠁴󠁿",
        "pais de gales" to "🏴󠁧󠁢󠁷󠁬󠁳󠁿", "gales" to "🏴󠁧󠁢󠁷󠁬󠁳󠁿", "wales" to "🏴󠁧󠁢󠁷󠁬󠁳󠁿",
        "irlanda" to "🇮🇪", "ireland" to "🇮🇪",
        "irlanda do norte" to "🇬🇧",
        "holanda" to "🇳🇱", "paises baixos" to "🇳🇱", "netherlands" to "🇳🇱",
        "belgica" to "🇧🇪", "belgium" to "🇧🇪",
        "suica" to "🇨🇭", "switzerland" to "🇨🇭",
        "austria" to "🇦🇹",
        "croacia" to "🇭🇷", "croatia" to "🇭🇷",
        "servia" to "🇷🇸", "serbia" to "🇷🇸",
        "polonia" to "🇵🇱", "poland" to "🇵🇱",
        "dinamarca" to "🇩🇰", "denmark" to "🇩🇰",
        "suecia" to "🇸🇪", "sweden" to "🇸🇪",
        "noruega" to "🇳🇴", "norway" to "🇳🇴",
        "finlandia" to "🇫🇮", "finland" to "🇫🇮",
        "ucrania" to "🇺🇦", "ukraine" to "🇺🇦",
        "russia" to "🇷🇺",
        "turquia" to "🇹🇷", "turkey" to "🇹🇷",
        "grecia" to "🇬🇷", "greece" to "🇬🇷",
        "republica tcheca" to "🇨🇿", "tchequia" to "🇨🇿",
        "hungria" to "🇭🇺", "hungary" to "🇭🇺",
        "romenia" to "🇷🇴", "romania" to "🇷🇴",
        "bulgaria" to "🇧🇬",
        "montenegro" to "🇲🇪",
        "moldavia" to "🇲🇩", "moldova" to "🇲🇩",
        "azerbaijao" to "🇦🇿", "azerbaijan" to "🇦🇿",
        "estados unidos" to "🇺🇸", "eua" to "🇺🇸", "usa" to "🇺🇸",
        "mexico" to "🇲🇽",
        "canada" to "🇨🇦",
        "jamaica" to "🇯🇲",
        "costa rica" to "🇨🇷",
        "panama" to "🇵🇦",
        "honduras" to "🇭🇳",
        "cuba" to "🇨🇺",
        "coreia do sul" to "🇰🇷", "south korea" to "🇰🇷",
        "china" to "🇨🇳",
        "australia" to "🇦🇺",
        "nova zelandia" to "🇳🇿",
        "arabia saudita" to "🇸🇦", "saudi arabia" to "🇸🇦",
        "catar" to "🇶🇦", "qatar" to "🇶🇦",
        "ira" to "🇮🇷", "iran" to "🇮🇷",
        "singapura" to "🇸🇬", "singapore" to "🇸🇬",
        "bangladesh" to "🇧🇩",
        "marrocos" to "🇲🇦", "morocco" to "🇲🇦",
        "nigeria" to "🇳🇬",
        "senegal" to "🇸🇳",
        "egito" to "🇪🇬", "egypt" to "🇪🇬",
        "camaroes" to "🇨🇲", "cameroon" to "🇨🇲",
        "gana" to "🇬🇭", "ghana" to "🇬🇭",
        "zambia" to "🇿🇲",
        "africa do sul" to "🇿🇦", "south africa" to "🇿🇦",
        "costa do marfim" to "🇨🇮",
        "tunisia" to "🇹🇳",
        "argelia" to "🇩🇿", "algeria" to "🇩🇿"
    )

    fun flagFor(teamName: String): String? {
        var norm = Normalizer.normalize(teamName.lowercase(), Normalizer.Form.NFD)
        norm = diacriticsRegex.replace(norm, "").trim()
        repeat(2) {
            norm = parensRegex.replace(norm, "").trim()
            norm = suffixRegex.replace(norm, "").trim()
        }
        return flags[norm]
    }
}

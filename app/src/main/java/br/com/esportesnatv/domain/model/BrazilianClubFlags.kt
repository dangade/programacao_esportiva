package br.com.esportesnatv.domain.model

import java.text.Normalizer

object BrazilianClubFlags {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val parensRegex = Regex("\\s*\\([^)]*\\)\\s*$")
    private val suffixRegex = Regex(
        "\\s*(?:\\b(?:feminino|feminina|masculino|masculina|women|woman|femeni|fem\\.?|masc\\.?|sub-?\\d+|u-?\\d+|s\\d+|fc|ec|sc|ac|f|m|w)\\b)\\s*$",
        RegexOption.IGNORE_CASE
    )

    private const val ESPN_SOCCER = "https://a.espncdn.com/i/teamlogos/soccer/500"
    private const val ESPN_NBA = "https://a.espncdn.com/i/teamlogos/nba/500"
    private const val ESPN_NHL = "https://a.espncdn.com/i/teamlogos/nhl/500"
    private const val S365_BASE = "https://imagecache.365scores.com/image/upload/f_png,w_48,h_48,c_limit,q_auto:eco,dpr_2"

    private val clubLogos: Map<String, String> = mapOf(
        // Brasileirão Série A (e respectivos times femininos/base)
        "athletico pr" to "$ESPN_SOCCER/3458.png",
        "athletico" to "$ESPN_SOCCER/3458.png",
        "atletico mg" to "$ESPN_SOCCER/7632.png",
        "atletico mineiro" to "$ESPN_SOCCER/7632.png",
        "bahia" to "$ESPN_SOCCER/9967.png",
        "botafogo" to "$ESPN_SOCCER/6086.png",
        "chapecoense" to "$ESPN_SOCCER/9318.png",
        "corinthians" to "$ESPN_SOCCER/874.png",
        "coritiba" to "$ESPN_SOCCER/3456.png",
        "cruzeiro" to "$ESPN_SOCCER/2022.png",
        "flamengo" to "$ESPN_SOCCER/819.png",
        "fluminense" to "$ESPN_SOCCER/3445.png",
        "gremio" to "$ESPN_SOCCER/6273.png",
        "internacional" to "$ESPN_SOCCER/1936.png",
        "inter" to "$ESPN_SOCCER/1936.png",
        "mirassol" to "$ESPN_SOCCER/9169.png",
        "palmeiras" to "$ESPN_SOCCER/2029.png",
        "red bull bragantino" to "$ESPN_SOCCER/6079.png",
        "rb bragantino" to "$ESPN_SOCCER/6079.png",
        "bragantino" to "$ESPN_SOCCER/6079.png",
        "remo" to "$ESPN_SOCCER/4936.png",
        "santos" to "$ESPN_SOCCER/2674.png",
        "sao paulo" to "$ESPN_SOCCER/2026.png",
        "vasco da gama" to "$ESPN_SOCCER/3454.png",
        "vasco" to "$ESPN_SOCCER/3454.png",
        "vitoria" to "$ESPN_SOCCER/3457.png",

        // Brasileirão Série B
        "america mineiro" to "$ESPN_SOCCER/6154.png",
        "america mg" to "$ESPN_SOCCER/6154.png",
        "athletic" to "$ESPN_SOCCER/20851.png",
        "atletico goianiense" to "$ESPN_SOCCER/10357.png",
        "atletico go" to "$ESPN_SOCCER/10357.png",
        "avai" to "$ESPN_SOCCER/9966.png",
        "botafogo sp" to "$ESPN_SOCCER/10281.png",
        "crb" to "$ESPN_SOCCER/9970.png",
        "ceara" to "$ESPN_SOCCER/9969.png",
        "criciuma" to "$ESPN_SOCCER/9971.png",
        "cuiaba" to "$ESPN_SOCCER/17313.png",
        "fortaleza" to "$ESPN_SOCCER/6272.png",
        "goias" to "$ESPN_SOCCER/3395.png",
        "juventude" to "$ESPN_SOCCER/6270.png",
        "londrina" to "$ESPN_SOCCER/17333.png",
        "novorizontino" to "$ESPN_SOCCER/18127.png",
        "nautico" to "$ESPN_SOCCER/7633.png",
        "operario pr" to "$ESPN_SOCCER/18187.png",
        "operario" to "$ESPN_SOCCER/18187.png",
        "ponte preta" to "$ESPN_SOCCER/3459.png",
        "sport" to "$ESPN_SOCCER/7635.png",
        "sport recife" to "$ESPN_SOCCER/7635.png",
        "sao bernardo" to "$ESPN_SOCCER/11268.png",
        "vila nova" to "$ESPN_SOCCER/9973.png",

        // Copa do Brasil / Séries C e D / Tradicionais
        "abc" to "$ESPN_SOCCER/9965.png",
        "asa" to "$ESPN_SOCCER/6196.png",
        "amazonas" to "$ESPN_SOCCER/21888.png",
        "america rn" to "$ESPN_SOCCER/7634.png",
        "america de natal" to "$ESPN_SOCCER/7634.png",
        "anapolis" to "$ESPN_SOCCER/18424.png",
        "boavista" to "$ESPN_SOCCER/900.png",
        "botafogo pb" to "$ESPN_SOCCER/17317.png",
        "csa" to "$ESPN_SOCCER/7531.png",
        "caxias do sul" to "$ESPN_SOCCER/17131.png",
        "caxias" to "$ESPN_SOCCER/17131.png",
        "ceilandia" to "$ESPN_SOCCER/6219.png",
        "cianorte" to "$ESPN_SOCCER/4909.png",
        "confianca" to "$ESPN_SOCCER/4875.png",
        "figueirense" to "$ESPN_SOCCER/3461.png",
        "guarani" to "$ESPN_SOCCER/3448.png",
        "itabaiana" to "$ESPN_SOCCER/6214.png",
        "joinville" to "$ESPN_SOCCER/13143.png",
        "juazeirense" to "$ESPN_SOCCER/18191.png",
        "madureira" to "$ESPN_SOCCER/4786.png",
        "manaus" to "$ESPN_SOCCER/18959.png",
        "nacional de manaus" to "$ESPN_SOCCER/17325.png",
        "nova iguacu" to "$ESPN_SOCCER/6087.png",
        "paysandu" to "$ESPN_SOCCER/15424.png",
        "portuguesa" to "$ESPN_SOCCER/4773.png",
        "portuguesa rj" to "$ESPN_SOCCER/18134.png",
        "santa cruz" to "$ESPN_SOCCER/4929.png",
        "sao luiz" to "$ESPN_SOCCER/7391.png",
        "sao luiz rs" to "$ESPN_SOCCER/7391.png",
        "tombense" to "$ESPN_SOCCER/17339.png",
        "uberlandia" to "$ESPN_SOCCER/9460.png",
        "volta redonda" to "$ESPN_SOCCER/4806.png",
        "ypiranga" to "$ESPN_SOCCER/4935.png",

        // Basquete NBB
        "paulistano" to "$S365_BASE/v2/Competitors/16031",
        "pinheiros" to "$S365_BASE/v1/Competitors/15645",
        "mogi" to "$S365_BASE/v1/Competitors/15646",
        "mogi das cruzes" to "$S365_BASE/v1/Competitors/15646",
        "brasilia" to "$S365_BASE/v3/Competitors/15635",
        "pato" to "$S365_BASE/v1/Competitors/57222",
        "pato basquete" to "$S365_BASE/v1/Competitors/57222",
        "franca" to "$S365_BASE/v3/Competitors/15650",
        "sesi franca" to "$S365_BASE/v3/Competitors/15650",
        "minas" to "$S365_BASE/v9/Competitors/16032",
        "sao jose" to "$S365_BASE/v2/Competitors/15644",
        "sao jose sp" to "$S365_BASE/v2/Competitors/15644",

        // Vôlei Superliga
        "maringa" to "$S365_BASE/v5/Competitors/69013",
        "sancor/londrina" to "$S365_BASE/v5/Competitors/69013",
        "barueri" to "$S365_BASE/v3/Competitors/16075",
        "paulistano barueri" to "$S365_BASE/v3/Competitors/16075",
        "brusque" to "$S365_BASE/v3/Competitors/72342",
        "abel moda volei" to "$S365_BASE/v3/Competitors/72342",

        // NBA (todos os 30 times)
        "atlanta hawks" to "$ESPN_NBA/atl.png", "hawks" to "$ESPN_NBA/atl.png",
        "boston celtics" to "$ESPN_NBA/bos.png", "celtics" to "$ESPN_NBA/bos.png",
        "brooklyn nets" to "$ESPN_NBA/bkn.png", "nets" to "$ESPN_NBA/bkn.png",
        "charlotte hornets" to "$ESPN_NBA/cha.png", "hornets" to "$ESPN_NBA/cha.png",
        "chicago bulls" to "$ESPN_NBA/chi.png", "bulls" to "$ESPN_NBA/chi.png",
        "cleveland cavaliers" to "$ESPN_NBA/cle.png", "cavaliers" to "$ESPN_NBA/cle.png", "cavs" to "$ESPN_NBA/cle.png",
        "dallas mavericks" to "$ESPN_NBA/dal.png", "mavericks" to "$ESPN_NBA/dal.png", "mavs" to "$ESPN_NBA/dal.png",
        "denver nuggets" to "$ESPN_NBA/den.png", "nuggets" to "$ESPN_NBA/den.png",
        "detroit pistons" to "$ESPN_NBA/det.png", "detr. pistons" to "$ESPN_NBA/det.png", "pistons" to "$ESPN_NBA/det.png",
        "golden state warriors" to "$ESPN_NBA/gs.png", "warriors" to "$ESPN_NBA/gs.png",
        "houston rockets" to "$ESPN_NBA/hou.png", "rockets" to "$ESPN_NBA/hou.png",
        "indiana pacers" to "$ESPN_NBA/ind.png", "pacers" to "$ESPN_NBA/ind.png",
        "la clippers" to "$ESPN_NBA/lac.png", "los angeles clippers" to "$ESPN_NBA/lac.png", "clippers" to "$ESPN_NBA/lac.png",
        "los angeles lakers" to "$ESPN_NBA/lal.png", "la lakers" to "$ESPN_NBA/lal.png", "lakers" to "$ESPN_NBA/lal.png",
        "memphis grizzlies" to "$ESPN_NBA/mem.png", "m. grizzlies" to "$ESPN_NBA/mem.png", "grizzlies" to "$ESPN_NBA/mem.png",
        "miami heat" to "$ESPN_NBA/mia.png", "heat" to "$ESPN_NBA/mia.png",
        "milwaukee bucks" to "$ESPN_NBA/mil.png", "bucks" to "$ESPN_NBA/mil.png",
        "minnesota timberwolves" to "$ESPN_NBA/min.png", "timberwolves" to "$ESPN_NBA/min.png", "wolves" to "$ESPN_NBA/min.png",
        "new orleans pelicans" to "$ESPN_NBA/no.png", "pelicans" to "$ESPN_NBA/no.png",
        "new york knicks" to "$ESPN_NBA/ny.png", "ny knicks" to "$ESPN_NBA/ny.png", "knicks" to "$ESPN_NBA/ny.png",
        "oklahoma city thunder" to "$ESPN_NBA/okc.png", "okc thunder" to "$ESPN_NBA/okc.png", "thunder" to "$ESPN_NBA/okc.png",
        "orlando magic" to "$ESPN_NBA/orl.png", "magic" to "$ESPN_NBA/orl.png",
        "philadelphia 76ers" to "$ESPN_NBA/phi.png", "76ers" to "$ESPN_NBA/phi.png", "sixers" to "$ESPN_NBA/phi.png",
        "phoenix suns" to "$ESPN_NBA/phx.png", "suns" to "$ESPN_NBA/phx.png",
        "portland trail blazers" to "$ESPN_NBA/por.png", "port. tr blazers" to "$ESPN_NBA/por.png", "trail blazers" to "$ESPN_NBA/por.png", "blazers" to "$ESPN_NBA/por.png",
        "sacramento kings" to "$ESPN_NBA/sac.png", "kings" to "$ESPN_NBA/sac.png",
        "san antonio spurs" to "$ESPN_NBA/sa.png", "spurs" to "$ESPN_NBA/sa.png",
        "toronto raptors" to "$ESPN_NBA/tor.png", "raptors" to "$ESPN_NBA/tor.png",
        "utah jazz" to "$ESPN_NBA/utah.png", "jazz" to "$ESPN_NBA/utah.png",
        "washington wizards" to "$ESPN_NBA/wsh.png", "wizards" to "$ESPN_NBA/wsh.png",

        // NHL (todos os 32 times)
        "anaheim ducks" to "$ESPN_NHL/ana.png", "ducks" to "$ESPN_NHL/ana.png",
        "boston bruins" to "$ESPN_NHL/bos.png", "bruins" to "$ESPN_NHL/bos.png",
        "buffalo sabres" to "$ESPN_NHL/buf.png", "sabres" to "$ESPN_NHL/buf.png",
        "calgary flames" to "$ESPN_NHL/cgy.png", "flames" to "$ESPN_NHL/cgy.png",
        "carolina hurricanes" to "$ESPN_NHL/car.png", "hurricanes" to "$ESPN_NHL/car.png",
        "chicago blackhawks" to "$ESPN_NHL/chi.png", "blackhawks" to "$ESPN_NHL/chi.png",
        "colorado avalanche" to "$ESPN_NHL/col.png", "avalanche" to "$ESPN_NHL/col.png",
        "columbus blue jackets" to "$ESPN_NHL/cbj.png", "blue jackets" to "$ESPN_NHL/cbj.png",
        "dallas stars" to "$ESPN_NHL/dal.png", "stars" to "$ESPN_NHL/dal.png",
        "detroit red wings" to "$ESPN_NHL/det.png", "red wings" to "$ESPN_NHL/det.png",
        "edmonton oilers" to "$ESPN_NHL/edm.png", "oilers" to "$ESPN_NHL/edm.png",
        "florida panthers" to "$ESPN_NHL/fla.png", "panthers" to "$ESPN_NHL/fla.png",
        "los angeles kings" to "$ESPN_NHL/la.png", "la kings" to "$ESPN_NHL/la.png",
        "minnesota wild" to "$ESPN_NHL/min.png", "wild" to "$ESPN_NHL/min.png",
        "montreal canadiens" to "$ESPN_NHL/mtl.png", "canadiens" to "$ESPN_NHL/mtl.png",
        "nashville predators" to "$ESPN_NHL/nsh.png", "predators" to "$ESPN_NHL/nsh.png",
        "new jersey devils" to "$ESPN_NHL/nj.png", "devils" to "$ESPN_NHL/nj.png",
        "new york islanders" to "$ESPN_NHL/nyi.png", "ny islanders" to "$ESPN_NHL/nyi.png", "islanders" to "$ESPN_NHL/nyi.png",
        "new york rangers" to "$ESPN_NHL/nyr.png", "ny rangers" to "$ESPN_NHL/nyr.png", "rangers" to "$ESPN_NHL/nyr.png",
        "ottawa senators" to "$ESPN_NHL/ott.png", "senators" to "$ESPN_NHL/ott.png",
        "philadelphia flyers" to "$ESPN_NHL/phi.png", "flyers" to "$ESPN_NHL/phi.png",
        "pittsburgh penguins" to "$ESPN_NHL/pit.png", "penguins" to "$ESPN_NHL/pit.png",
        "san jose sharks" to "$ESPN_NHL/sj.png", "sj sharks" to "$ESPN_NHL/sj.png", "sharks" to "$ESPN_NHL/sj.png",
        "seattle kraken" to "$ESPN_NHL/sea.png", "kraken" to "$ESPN_NHL/sea.png",
        "st louis blues" to "$ESPN_NHL/stl.png", "st. louis blues" to "$ESPN_NHL/stl.png", "blues" to "$ESPN_NHL/stl.png",
        "tampa bay lightning" to "$ESPN_NHL/tb.png", "tb lightning" to "$ESPN_NHL/tb.png", "lightning" to "$ESPN_NHL/tb.png",
        "toronto maple leafs" to "$ESPN_NHL/tor.png", "maple leafs" to "$ESPN_NHL/tor.png",
        "utah mammoth" to "$ESPN_NHL/utah.png", "utah hockey club" to "$ESPN_NHL/utah.png", "mammoth" to "$ESPN_NHL/utah.png",
        "vancouver canucks" to "$ESPN_NHL/van.png", "canucks" to "$ESPN_NHL/van.png",
        "vegas golden knights" to "$ESPN_NHL/vgk.png", "golden knights" to "$ESPN_NHL/vgk.png",
        "washington capitals" to "$ESPN_NHL/wsh.png", "capitals" to "$ESPN_NHL/wsh.png",
        "winnipeg jets" to "$ESPN_NHL/wpg.png", "jets" to "$ESPN_NHL/wpg.png"
    )

    fun logoUrlFor(teamName: String): String? {
        var norm = Normalizer.normalize(teamName.lowercase(), Normalizer.Form.NFD)
        norm = diacriticsRegex.replace(norm, "").replace("-", " ").replace(Regex("\\s+"), " ").trim()

        clubLogos[norm]?.let { return it }

        // Remove múltiplos sufixos como "s20 F", "(F)", "Feminino", "FC" até encontrar o clube masculino equivalente
        repeat(4) {
            val before = norm
            norm = parensRegex.replace(norm, "").trim()
            norm = suffixRegex.replace(norm, "").trim()
            if (norm == before) return clubLogos[norm]
            clubLogos[norm]?.let { return it }
        }
        return clubLogos[norm]
    }
}

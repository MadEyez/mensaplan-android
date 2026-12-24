package org.mensaplan.app

import java.text.Normalizer

private val marker = Regex("""(?:«|<<)\s*([VGRSF](?:\s*[,/+]\s*[VGRSF])*)\s*(?:»|>>)""")
private val labels = mapOf('V' to "🌱 Vegetarisch", 'G' to "🐔 Geflügel", 'R' to "🐄 Rind",
    'S' to "🐖 Schwein", 'F' to "🐟 Fisch")

val Meal.menuLabels: List<String> get() {
    val codes = marker.findAll(title).flatMap { it.groupValues[1].asSequence() }.toMutableSet()
    // A vegetarian side does not make the entire meal vegetarian.
    if (codes.any { it in "GRSF" }) codes.remove('V')
    return codes.mapNotNull(labels::get)
}

val Meal.badges get() = menuLabels.joinToString(" · ")
private val Meal.originalDisplay get() = marker.replace(title, "").trim().replace(Regex(""" +,"""), ",").replace(Regex(""" {2,}"""), " ").replaceFirst(Regex(",\\s*"), ",\n")
private val toppingLabel = Regex("""(?i)\b(?:tages)?topping\b[\s,:;]*(?:heute\b[\s,:;]*)?""")
val Meal.display: String get() {
    val text = originalDisplay
    val label = toppingLabel.find(text) ?: return text
    val main = text.take(label.range.first).trimEnd { it.isWhitespace() || it in ",;:.-" }
    val extra = text.substring(label.range.last + 1).replace(",\n", ", ").trimStart('+', ' ')
    return when {
        main.isEmpty() -> extra.ifEmpty { text }
        extra.isEmpty() -> main
        else -> "$main\n+ $extra"
    }
}
val Meal.key get() = Normalizer.normalize(originalDisplay.substringBefore('\n').lowercase(), Normalizer.Form.NFC)
    .replace("ß", "ss").replace(Regex("[^\\p{L}\\p{N}_]+"), " ").trim()

private val foods = listOf(
    "🍠" to Regex("(?:sü(?:ß|ss)kartoffel(?:n|würfel)?)\\b"),
    "🌮" to Regex("(?:tacos?|quesadillas?)\\b"),
    "🥪" to Regex("(?:sandwich(?:es)?|baguettes?|toast|panini)\\b"),
    "🥨" to Regex("(?:breze(?:l|ln|n)?|laugenstangen?)\\b"),
    "🥐" to Regex("(?:croissants?)\\b"),
    "🍣" to Regex("(?:sushi|maki)\\b"),
    "stew" to Regex("(?:suppen?|ragout)\\b"),
    "🍚" to Regex("(?:risotto|paella|reisauflauf|reisgericht)\\b"),
    "🧇" to Regex("(?:waffeln?)\\b"),
    "🥧" to Regex("(?:strudel|quiche|(?<!reibe)kuchen|tarte)\\b"),
    "🍮" to Regex("(?:pudding|flammeri)\\b"),
    "🥣" to Regex("(?:porridge|müsli|joghurt|jogurt|quark|haferbrei)\\b"),
    "🍉" to Regex("(?:melone|obstteller|obstbecher|obstsalat)\\b"),
    "maultaschen" to Regex("(?:dumplings?|pelmeni|pierogi|gyoza)\\b"),
    "pasta_tomato" to Regex("(?:nudeln?|nudel(?:pfanne|auflauf|gericht)|pasta|spaghetti|spagetti|makk?aroni|tagliatelle|penne|fuss?ili|fusilli|farfalle|rigatoni|linguine|cannelloni|carbonara|hörnchen)\\b"),
    "🍳" to Regex("(?:rührei|spiegeleier|spiegelei|omelett[e]?|bauernfrühstück|frittata|\\bei|eier|senfei|solei)\\b"),
    "🍄" to Regex("(?:champignons?|pilzpfanne|pilzgeschnetzeltes)\\b"),
    "hotdog" to Regex("(?:wurst|würstchen|würste|wiener)\\b"),
    "🍤" to Regex("(?:garnelen?|shrimps?|scampi)\\b"),
    "fish_fillet" to Regex("(?:fisch|lachs|forelle|scholle|pangasius|kabeljau|matjes|hering|zander|thunfisch)\\b"),
    "🥩" to Regex("(?:rind|beef|steaks?|hackfleisch|fleischkäse|leberkäse|kass[e]?ler|koteletts?|rippchen|rouladen?|braten|speck|bacon)\\b"),
    "🥔" to Regex("(?:kartoffeln?|kroketten?|püree)\\b"),
    "🍚" to Regex("(?:\\breis|langkornreis|basmatireis|naturreis|vollkornreis|wildreis|jasminreis)\\b"),
    "🧀" to Regex("(?:käse|mozzarella|feta|halloumi|camembert)\\b"),
    "veggie_pan" to Regex("(?:ratatouille|shakshuka|moussaka)\\b"),
    "🥦" to Regex("(?:brokkoli|blumenkohl|gemüse|grünkohl|wirsing|rotkohl|sauerkraut|\\berbsen|zuckererbsen|maiskolben|\\bmais|auberginen?|paprika(?:schoten?)?|peperoni|linsen|bohnen|kichererbsen|tomaten?)\\b"),
    "🥕" to Regex("(?:möhren?|karotten?)\\b"),
    "🥯" to Regex("(?:bagels?)\\b"),
    "🥖" to Regex("(?:fladenbrot|naan(?:brot)?|brot|brötchen)\\b"),
    "drumstick" to Regex("hähnchen|hühnchen|huhn|hühner|geflügel|\\bpute|chicken|ent(?:enbrust|enkeule)"),
    "🥩" to Regex("schwein|fleisch|hackbraten"),
    "🥔" to Regex("kartoffel"),
    "🥦" to Regex("\\b(?:vegetarisch|vegan)(?:e[rsnm]?)?\\b"),
)

private val special = listOf(
    "salad" to Regex("(?:salat(?:teller|bar|buffet|schale|bowl|e)?|bowl)\\b"),
    "pizza" to Regex("pizza|pizzen|pizzabrötchen|pizzaschnecken?|flammkuchen"),
    "burger" to Regex("burger"),
    "wrap" to Regex("wraps?|burritos?|dürüm|enchiladas?"),
    "falafel" to Regex("falafeln?|döner|kebab|kebap|pita"),
    "nuggets" to Regex("nuggets?\\b"),
    "patties" to Regex("frikadellen?\\b|bratlinge?\\b|buletten?\\b|fleischpflanzerl\\b"),
    "gnocchi" to Regex("gnocchi"),
    "fricassee" to Regex("frikassee\\b"),
    "goulash" to Regex("gulasch\\b"),
    "cevapcici" to Regex("[cćč]evap[cč]i[cć]i\\b"),
    "gyros" to Regex("gyros"),
    "germknoedel" to Regex("germknödeln?|dampfnudeln?|hefekl[oö](?:ß|ss|e)"),
    "lasagna" to Regex("lasagn[ae]\\b"),
    "tortellini" to Regex("tortell[io]ni\\b"),
    "maultaschen" to Regex("maultaschen?|ravioli|schlutzkrapfen|teigtaschen?"),
    "spaetzle" to Regex("spätzl[ei]\\b"),
    "bolognese" to Regex("bolognese\\b"),
    "mac_cheese" to Regex("mac\\s*(?:&|and|und)\\s*cheese|käsenudeln?|käsemakk?aroni"),
    "strips" to Regex("geschnetzelte|bruststreifen|fleischstreifen|hähnchenstreifen|putenstreifen|stroganoff"),
    "cutlet" to Regex("schnitzel|cordon bleu"),
    "sticks" to Regex("fischstäbchen|fischsticks"),
    "fish_fillet" to Regex("backfisch|fischfilets?|seelachs(?:filet)?|schlemmerfilet|lachsfilets?|pangasius|kabeljau|zander|scholle"),
    "chicken_breast" to Regex("hähnchenbrust(?:filet)?|hähnchenfilet|putenbrust(?:filet)?|putensteak|geflügelbrust"),
    "drumstick" to Regex("drumsticks?|hähnchenkeulen?|hähnchenschenkel|hühnerkeulen?|hühnerschenkel|chicken\\s*wings|geflügelkeulen?|entenkeulen?"),
    "gratin" to Regex("auflauf|gratin"),
    "balls" to Regex("hackbällchen|fleischbällchen|klopse?|köttbullar"),
    "sausage" to Regex("curryw(?:urst|ürste)\\b"),
    "bratwurst" to Regex("(?:rost)?bratw(?:urst|ürste|ürstchen)\\b|bockw(?:urst|ürste|ürstchen)\\b"),
    "hotdog" to Regex("hot\\s*dogs?|würstchen\\s+im\\s+schlafrock|wiener\\s*würstchen|wienerle"),
    "chili" to Regex("chili\\s+(?:con|sin)\\s+carne|\\bchili\\b"),
    "curry" to Regex("curry(?!wurst|würst)(?:s|gericht|pfanne|topf)?\\b|\\bdh?al\\b"),
    "cream_soup" to Regex("(?:kürbis|tomaten|brokkoli|blumenkohl|champignon|pilz|spargel|möhren|karotten|kartoffel)?cremesuppen?|(?:kürbis|tomaten)suppen?"),
    "noodle_soup" to Regex("(?:hühner)?nudelsuppen?|hühnersuppen?|ramen|\\bpho\\b"),
    "stew" to Regex("eintöpfe|eintopf|gemüsesuppen?|kartoffelsuppen?|erbsensuppen?|linsensuppen?|bohnensuppen?|gulaschsuppen?|knödelsuppen?"),
    "stuffed_pepper" to Regex("gefüllte\\s+(?:paprika|aubergine|zucchini)|paprikaschoten?"),
    "spinach_egg" to Regex("(?:rahm|blatt)?spinat\\b"),
    "baked_potato" to Regex("(?:ofen|folien|back)kartoffeln?\\b"),
    "fries" to Regex("pommes(?:\\s*frites)?|potato\\s*wedges|kartoffelecken|bratkartoffeln?"),
    "quark" to Regex("pellkartoffeln?|quarkkeulchen|quarkküchlein"),
    "pancake" to Regex("pfannkuchen|eierkuchen|kaiserschmarrn?|crepes?|pancakes?|plinsen|palatschinken"),
    "rice_pudding" to Regex("milchreis|grießbrei|grießflammeri"),
    "veggie_pan" to Regex("(?:gemüse|reis|asia|tofu|hirten|schupfnudel|bauern)pfannen?\\b|\\bwok\\b"),
    "fritters" to Regex("(?:kartoffelpuffer|röstis?|reibekuchen|reiberdatschi)\\b"),
    "dumplings" to Regex("(?:knödeln?|klößen?|kloß)\\b"),
    "mash" to Regex("kartoffelbrei|kartoffelpüree|kartoffelstampf"),
)

private val specialFull = listOf(
    "bolognese" to Regex("bolognese\\b"),
    "pasta_tomato" to Regex("(?:nudeln?|pasta|spaghetti|spagetti|penne|fuss?ili|farfalle|rigatoni|tagliatelle|makk?aroni|hörnchen).*tomatens(?:oße|auce)", RegexOption.DOT_MATCHES_ALL),
    "mac_cheese" to Regex("(?:nudeln?|pasta|penne|makk?aroni|hörnchen).*käses(?:oße|auce|ahne)", RegexOption.DOT_MATCHES_ALL),
    "baked_potato" to Regex("(?:ofen|folien|back)kartoffeln?"),
    "quark" to Regex("(?:pell)?kartoffeln?.*quark", RegexOption.DOT_MATCHES_ALL),
    "spinach_egg" to Regex("(?:rahm|blatt)?spinat.*\\bei(?:er)?\\b", RegexOption.DOT_MATCHES_ALL),
    "curry" to Regex("curry(?!wurst|würst)s?\\b"),
)

val illustrations = mapOf(
    "cutlet" to (R.drawable.dish_cutlet to "Schnitzel"),
    "nuggets" to (R.drawable.dish_nuggets to "Nuggets"),
    "chicken_breast" to (R.drawable.dish_chicken_breast to "Hähnchenbrust"),
    "drumstick" to (R.drawable.dish_drumstick to "Hähnchenkeule"),
    "patties" to (R.drawable.dish_patties to "Frikadellen"),
    "balls" to (R.drawable.dish_balls to "Klopse"),
    "strips" to (R.drawable.dish_strips to "Geschnetzeltes"),
    "fricassee" to (R.drawable.dish_fricassee to "Frikassee"),
    "goulash" to (R.drawable.dish_goulash to "Gulasch"),
    "cevapcici" to (R.drawable.dish_cevapcici to "Ćevapčići"),
    "gyros" to (R.drawable.dish_gyros to "Gyros"),
    "sausage" to (R.drawable.dish_sausage to "Currywurst"),
    "bratwurst" to (R.drawable.dish_bratwurst to "Bratwurst"),
    "hotdog" to (R.drawable.dish_hotdog to "Hot Dog"),
    "sticks" to (R.drawable.dish_sticks to "Fischstäbchen"),
    "fish_fillet" to (R.drawable.dish_fish_fillet to "Backfisch"),
    "bolognese" to (R.drawable.dish_bolognese to "Bolognese"),
    "pasta_tomato" to (R.drawable.dish_pasta_tomato to "Tomatenpasta"),
    "mac_cheese" to (R.drawable.dish_mac_cheese to "Käsenudeln"),
    "spaetzle" to (R.drawable.dish_spaetzle to "Spätzle"),
    "lasagna" to (R.drawable.dish_lasagna to "Lasagne"),
    "tortellini" to (R.drawable.dish_tortellini to "Tortellini"),
    "gnocchi" to (R.drawable.dish_gnocchi to "Gnocchi"),
    "maultaschen" to (R.drawable.dish_maultaschen to "Maultaschen"),
    "gratin" to (R.drawable.dish_gratin to "Auflauf"),
    "veggie_pan" to (R.drawable.dish_veggie_pan to "Gemüsepfanne"),
    "stuffed_pepper" to (R.drawable.dish_stuffed_pepper to "Gefüllte Paprika"),
    "spinach_egg" to (R.drawable.dish_spinach_egg to "Spinat mit Ei"),
    "stew" to (R.drawable.dish_stew to "Eintopf"),
    "cream_soup" to (R.drawable.dish_cream_soup to "Cremesuppe"),
    "noodle_soup" to (R.drawable.dish_noodle_soup to "Nudelsuppe"),
    "chili" to (R.drawable.dish_chili to "Chili"),
    "curry" to (R.drawable.dish_curry to "Curry"),
    "salad" to (R.drawable.dish_salad to "Salatteller"),
    "pizza" to (R.drawable.dish_pizza to "Pizza"),
    "burger" to (R.drawable.dish_burger to "Burger"),
    "wrap" to (R.drawable.dish_wrap to "Wrap"),
    "falafel" to (R.drawable.dish_falafel to "Falafel"),
    "fries" to (R.drawable.dish_fries to "Pommes"),
    "fritters" to (R.drawable.dish_fritters to "Puffer"),
    "dumplings" to (R.drawable.dish_dumplings to "Klöße"),
    "mash" to (R.drawable.dish_mash to "Kartoffelbrei"),
    "quark" to (R.drawable.dish_quark to "Pellkartoffeln mit Quark"),
    "baked_potato" to (R.drawable.dish_baked_potato to "Ofenkartoffel"),
    "plate" to (R.drawable.dish_plate to "Mittagessen"),
    "pancake" to (R.drawable.dish_pancake to "Pfannkuchen"),
    "rice_pudding" to (R.drawable.dish_rice_pudding to "Milchreis"),
    "germknoedel" to (R.drawable.dish_germknoedel to "Germknödel"),
)

val categories = mapOf(
    "Fleisch & Fisch" to listOf(
        "cutlet", "nuggets", "chicken_breast", "drumstick", "patties", "balls", "strips", "fricassee",
        "goulash", "cevapcici", "gyros", "sausage", "bratwurst", "hotdog", "sticks", "fish_fillet"
    ),
    "Pasta, Auflauf & Pfanne" to listOf(
        "bolognese", "pasta_tomato", "mac_cheese", "spaetzle", "lasagna", "tortellini",
        "gnocchi", "maultaschen", "gratin", "veggie_pan", "stuffed_pepper", "spinach_egg"
    ),
    "Suppen, Streetfood & Beilagen" to listOf(
        "stew", "cream_soup", "noodle_soup", "chili", "curry", "salad", "pizza", "burger", "wrap",
        "falafel", "fries", "fritters", "dumplings", "mash", "quark", "baked_potato", "plate"
    ),
    "Süßes" to listOf("pancake", "rice_pudding", "germknoedel"),
    "Weitere Symbole" to "🍚 🍳 🍮 🥣 🍉 🥧 🧇 🍠 🥪 🌮 🥨 🥐 🥯 🥖 🍣 🍤 🧀 🥩 🥔 🥦 🍄 🥕 🍎 🍌 🍓 🍦 🍩 🥛".split(" "),
)

private fun List<Pair<String, Regex>>.match(text: String) = firstOrNull { it.second.containsMatchIn(text) }?.first
private val splitMain = Regex("""[,;\n]|\b(?:tages)?topping\b|\s+(?:mit|dazu|an|auf|in|zu)\s+""")
private val hyphen = Regex("""(?<=[\p{L}\d])[‐‑–-](?=[\p{L}\d])""")
private val Meal.normalized get() = Normalizer.normalize(originalDisplay.lowercase(), Normalizer.Form.NFC)
    .replace("ê", "e").replace(Regex("«[^»]*»"), "").trim().replace(hyphen, "")

val Meal.automatic get(): String {
    val name = normalized
    if (placeholder) return "plate"
    val main = name.split(splitMain, limit = 2).first()
    if (main.startsWith("salatteller") || main.endsWith("salat")) return "salad"
    return special.match(main) ?: specialFull.match(name) ?: foods.match(main) ?: foods.match(name) ?: "plate"
}

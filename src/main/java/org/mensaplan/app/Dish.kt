package org.mensaplan.app

import java.text.Normalizer

private val marker = Regex("""(?:«|<<)\s*([VGRSF](?:\s*[,/+]\s*[VGRSF])*)\s*(?:»|>>)""")
private val labels = mapOf('V' to "🌱 Vegetarisch", 'G' to "🐔 Geflügel", 'R' to "🐄 Rind",
    'S' to "🐖 Schwein", 'F' to "🐟 Fisch")
val Meal.menuLabels get() = marker.findAll(title).flatMap { it.groupValues[1].asSequence() }
    .mapNotNull { labels[it] }.distinct().toList()
val Meal.badges get() = menuLabels.joinToString(" · ")
val Meal.display get() = marker.replace(title, "").trim().replace(Regex(""" +,"""), ",").replace(Regex(""" {2,}"""), " ").replaceFirst(Regex(",\\s*"), ",\n")
val Meal.key get() = Normalizer.normalize(display.substringBefore('\n').lowercase(), Normalizer.Form.NFC)
    .replace("ß", "ss").replace(Regex("[^\\p{L}\\p{N}_]+"), " ").trim()
private val foods = listOf(
    "🥗" to Regex("(?:salat(?:teller|bar|buffet|schale|bowl|e)?|bowl)\\b"),
    "🐟" to Regex("(?:fisch\\s*nuggets?)\\b"),
    "🧆" to Regex("(?:gemüse\\s*nuggets?)\\b"),
    "🍖" to Regex("(?:[cćč]evap[cč]i[cć]i|gyrosreispfanne)\\b"),
    "🥘" to Regex("(?:hirtenpfanne|gnocchi(?:gemüse)?pfanne)\\b"),
    "🍠" to Regex("(?:sü(?:ß|ss)kartoffel(?:n|würfel)?)\\b"),
    "🍕" to Regex("(?:pizza|pizzen|pizzabrötchen|pizzaschnecken?|flammkuchen)\\b"),
    "🍔" to Regex("(?:burger)\\b"),
    "🌯" to Regex("(?:wraps?|burritos?|dürüm|enchiladas?)\\b"),
    "🥙" to Regex("(?:döner|kebab|kebap|pita|falafeln?)\\b"),
    "🌮" to Regex("(?:tacos?|quesadillas?)\\b"),
    "🥪" to Regex("(?:sandwich(?:es)?|baguettes?|toast|panini)\\b"),
    "🥨" to Regex("(?:breze(?:l|ln|n)?|laugenstangen?)\\b"),
    "🥐" to Regex("(?:croissants?)\\b"),
    "🍣" to Regex("(?:sushi|maki)\\b"),
    "🍜" to Regex("(?:ramen|nudelsuppe|pho)\\b"),
    "🌭" to Regex("(?:curryw(?:urst|ürste)|hotdogs?)\\b"),
    "🍲" to Regex("(?:suppen?|eintöpfe|eintopf|frikassee|gulasch|ragout|chili con carne|chili sin carne|chili)\\b"),
    "🍛" to Regex("(?:curry|currys|currygericht|dal|dhal)\\b"),
    "🍚" to Regex("(?:reispfanne|risotto|paella|milchreis|reisauflauf|reisgericht)\\b"),
    "🥞" to Regex("(?:pfannkuchen|eierkuchen|kaiserschmarrn?|crepes?|pancakes?|quarkkeulchen|quarkküchlein|plinsen|pufferchen)\\b"),
    "🧇" to Regex("(?:waffeln?)\\b"),
    "🥧" to Regex("(?:strudel|quiche|(?<!reibe)kuchen|tarte)\\b"),
    "🍮" to Regex("(?:pudding|grießbrei|grießflammeri|flammeri)\\b"),
    "🥣" to Regex("(?:porridge|müsli|joghurt|jogurt|quark|haferbrei)\\b"),
    "🍉" to Regex("(?:melone|obstteller|obstbecher)\\b"),
    "🍟" to Regex("(?:pommes(?: frites)?|potato wedges|kartoffelecken)\\b"),
    "🥔" to Regex("(?:kartoffel(?:gratin|puffer|brei|auflauf|pfanne|taschen?|taler|stampf|püree)|röstis?|reibekuchen|reiberdatschi)\\b"),
    "🥟" to Regex("(?:maultaschen?|teigtaschen?|dumplings?|pelmeni|pierogi|gyoza)\\b"),
    "🍝" to Regex("(?:nudeln?|nudel(?:pfanne|auflauf|gericht)|pasta|spaghetti|spagetti|makk?aroni|spätzle|lasagn[ae]|gnocchi|tagliatelle|penne|ravioli|tortellini|tortelloni|fuss?ili|fusilli|farfalle|rigatoni|bolognese|linguine|cannelloni|carbonara|mac and cheese|spätzli|hörnchen)\\b"),
    "🍳" to Regex("(?:rührei|spiegeleier|spiegelei|omelett[e]?|bauernfrühstück|frittata)\\b"),
    "🥚" to Regex("(?:\\bei|eier|senfei|solei)\\b"),
    "🍄" to Regex("(?:champignons?|pilzpfanne|pilzgeschnetzeltes)\\b"),
    "🧆" to Regex("(?:bratlinge?|gemüsefrikadellen?|gemüsebällchen|linsenbällchen)\\b"),
    "🍗" to Regex("(?:drumsticks?|nuggets?|chicken wings|hähnchenschnitzel|putenschnitzel)\\b"),
    "🍖" to Regex("(?:schnitzel|koteletts?|cordon bleu|gyros|souvlaki|rippchen|frikadellen?|köttbullar|buletten?|hackbällchen|fleischbällchen|klopse?|köfte|rouladen?|braten)\\b"),
    "🌭" to Regex("(?:wurst|würstchen|würste|wiener|hot dogs?)\\b"),
    "🍤" to Regex("(?:garnelen?|shrimps?|scampi)\\b"),
    "🐟" to Regex("(?:fisch|lachs|forelle|scholle|pangasius|kabeljau|matjes|fischstäbchen|fischsticks?|fischfilet|backfisch|schlemmerfilet|hering|zander|lachsfilet)\\b"),
    "🥓" to Regex("(?:speck|bacon)\\b"),
    "🥩" to Regex("(?:rind|beef|steaks?|hackfleisch|fleischkäse|leberkäse|kass[e]?ler)\\b"),
    "🍠" to Regex("(?:süßkartoffeln?)\\b"),
    "🥔" to Regex("(?:kartoffeln?|kroketten?|knödeln?|klößen?|kloß|klößchen|püree)\\b"),
    "🍚" to Regex("(?:\\breis|langkornreis|basmatireis|naturreis|vollkornreis|wildreis|jasminreis)\\b"),
    "🧀" to Regex("(?:käse|mozzarella|feta|halloumi|camembert)\\b"),
    "🥘" to Regex("(?:auflauf|gratin|gemüsepfanne|schupfnudelpfanne|ratatouille|shakshuka)\\b"),
    "🥦" to Regex("(?:brokkoli|blumenkohl|gemüse)\\b"),
    "🥬" to Regex("(?:spinat|grünkohl|wirsing|rotkohl|sauerkraut)\\b"),
    "🫛" to Regex("(?:\\berbsen|zuckererbsen)\\b"),
    "🌽" to Regex("(?:maiskolben|\\bmais)\\b"),
    "🍆" to Regex("(?:auberginen?|moussaka)\\b"),
    "🌶️" to Regex("(?:paprika(?:schoten?)?|peperoni)\\b"),
    "🫘" to Regex("(?:linsen|bohnen|kichererbsen)\\b"),
    "🥕" to Regex("(?:möhren?|karotten?)\\b"),
    "🍅" to Regex("(?:tomaten?)\\b"),
    "🥯" to Regex("(?:bagels?)\\b"),
    "🫓" to Regex("(?:fladenbrot|naan(?:brot)?)\\b"),
    "🥖" to Regex("(?:brot|brötchen)\\b"),
    "🍗" to Regex("hähnchen|hühnchen|huhn|hühner|geflügel|\\bpute|chicken|ent(enbrust|enkeule)"),
    "🐟" to Regex("fisch|lachs|thunfisch"),
    "🥩" to Regex("\\brind|beef"),
    "🍖" to Regex("schwein|fleisch|hackbraten|geschnetzeltes"),
    "🥔" to Regex("kartoffel"),
    "🥦" to Regex("gemüse|brokkoli"),
    "🥦" to Regex("\\b(?:vegetarisch|vegan)(?:e[rsnm]?)?\\b"),
)

private val special = listOf(
    "nuggets" to Regex("nuggets?\\b"),
    "patties" to Regex("frikadellen?\\b|bratlinge?\\b|buletten?\\b"),
    "gnocchi" to Regex("gnocchi"),
    "fricassee" to Regex("frikassee\\b"),
    "goulash" to Regex("gulasch\\b"),
    "cevapcici" to Regex("[cćč]evap[cč]i[cć]i\\b"),
    "gyros" to Regex("gyros"),
    "quark" to Regex("quarkkeulchen|quarkküchlein"),
    "lasagna" to Regex("lasagn[ae]\\b"),
    "tortellini" to Regex("tortell[io]ni\\b"),
    "spaetzle" to Regex("spätzl[ei]\\b"),
    "bolognese" to Regex("bolognese\\b"),
    "strips" to Regex("geschnetzelte|bruststreifen|fleischstreifen|hähnchenstreifen|putenstreifen|stroganoff"),
    "cutlet" to Regex("schnitzel|cordon bleu"),
    "sticks" to Regex("fischstäbchen|fischsticks"),
    "gratin" to Regex("auflauf|gratin"),
    "balls" to Regex("hackbällchen|fleischbällchen|klopse|köttbullar"),
    "sausage" to Regex("curryw(?:urst|ürste)\\b"),
    "fritters" to Regex("(?:kartoffelpuffer|röstis?|reibekuchen|reiberdatschi)\\b"),
    "dumplings" to Regex("(?:knödeln?|klößen?|kloß)\\b"),
    "mash" to Regex("kartoffelbrei|kartoffelpüree|kartoffelstampf"),
)

private val toppings = listOf(
    "🐟" to Regex("thunfisch|lachs"),
    "🥚" to Regex("\\beier?\\b|\\bei\\b"),
    "🧀" to Regex("käse|mozzarella|feta"),
    "🥓" to Regex("schinken|speck"),
    "🍗" to Regex("hähnchen|pute|chicken"),
    "🥖" to Regex("cro[uû]tons?"),
    "🧆" to Regex("falafel"),
    "🥔" to Regex("rösti"),
    "🫑" to Regex("paprika"),
    "🥬" to Regex("rotkraut|rotkohl"),
    "🌻" to Regex("sonnenblumenkerne"),
    "🎃" to Regex("kürbiskerne"),
    "🥦" to Regex("gemüse"),
)

val illustrations = mapOf(
    "nuggets" to (R.drawable.dish_nuggets to "Nuggets"),
    "patties" to (R.drawable.dish_patties to "Frikadellen"),
    "gnocchi" to (R.drawable.dish_gnocchi to "Gnocchi"),
    "fricassee" to (R.drawable.dish_fricassee to "Frikassee"),
    "goulash" to (R.drawable.dish_goulash to "Gulasch"),
    "cevapcici" to (R.drawable.dish_cevapcici to "Ćevapčići"),
    "gyros" to (R.drawable.dish_gyros to "Gyros"),
    "quark" to (R.drawable.dish_quark to "Quarkkeulchen"),
    "lasagna" to (R.drawable.dish_lasagna to "Lasagne"),
    "tortellini" to (R.drawable.dish_tortellini to "Tortellini"),
    "spaetzle" to (R.drawable.dish_spaetzle to "Spätzle"),
    "bolognese" to (R.drawable.dish_bolognese to "Bolognese"),
    "strips" to (R.drawable.dish_strips to "Geschnetzeltes"),
    "cutlet" to (R.drawable.dish_cutlet to "Schnitzel"),
    "sticks" to (R.drawable.dish_sticks to "Fischstäbchen"),
    "gratin" to (R.drawable.dish_gratin to "Auflauf"),
    "balls" to (R.drawable.dish_balls to "Bällchen"),
    "sausage" to (R.drawable.dish_sausage to "Currywurst"),
    "fritters" to (R.drawable.dish_fritters to "Puffer"),
    "dumplings" to (R.drawable.dish_dumplings to "Klöße"),
    "mash" to (R.drawable.dish_mash to "Püree"),
)

val categories = mapOf(
    "Mensagerichte" to "nuggets patties gnocchi fricassee goulash cevapcici gyros quark lasagna tortellini spaetzle bolognese strips cutlet sticks gratin balls sausage fritters dumplings mash".split(" "),
    "Warme Küche" to "🥘 🍲 🍛 🍝 🍜 🍚 🥣 🫕 🍳 🥟 🧆 🍱 🍙 🍣 🍤 🍥 🍢 🥡 🍘 🍠 🫔".split(" "),
    "Snacks & Brot" to "🍕 🍔 🍟 🌭 🥪 🌮 🌯 🥙 🥨 🥐 🥯 🥖 🍞 🫓 🥞 🧇 🧀 🥚 🧈 🥫 🍿".split(" "),
    "Fleisch & Fisch" to "🍗 🥩 🍖 🥓 🐟 🐠 🦐 🦑 🦀 🦞 🦪".split(" "),
    "Gemüse & Salat" to "🥗 🥔 🥕 🥦 🥬 🥒 🍅 🍄 🌽 🫘 🫛 🍆 🫑 🌶️ 🧅 🧄 🥑 🫒 🥜 🌰 🫚".split(" "),
    "Obst" to "🍎 🍏 🍐 🍌 🍊 🍋 🍉 🍇 🍓 🫐 🍈 🍒 🍑 🥭 🍍 🥝 🥥".split(" "),
    "Süßes & Getränke" to "🍮 🍰 🥧 🍪 🍫 🧁 🍩 🍯 🍦 🍨 🍧 🥠 🎂 🍬 🍡 🥛 🧃 🥤 🧋 🫖 🍵".split(" "),
)

private fun List<Pair<String, Regex>>.match(text: String) = firstOrNull { it.second.containsMatchIn(text) }?.first
private val splitMain = Regex("""[,;\n]|\b(?:tages)?topping\b|\s+(?:mit|dazu|an|auf|in|zu)\s+""")
private val splitTopping = Regex("""\b(?:tages)?topping\b|[,;\n]|\s+mit\s+""")
private val hyphen = Regex("""(?<=[\p{L}\d])[‐‑–-](?=[\p{L}\d])""")
private val Meal.normalized get() = Normalizer.normalize(display.lowercase(), Normalizer.Form.NFC)
    .replace("ê", "e").replace(Regex("«[^»]*»"), "").trim().replace(hyphen, "")

val Meal.automatic get(): String {
    val name = normalized
    if (placeholder) return "🍽️"
    val main = name.split(splitMain, limit = 2).first()
    if (main.startsWith("salatteller")) return "🥗"
    return special.match(main) ?: foods.match(main) ?: foods.match(name) ?: "🍽️"
}

val Meal.topping get(): String {
    val name = normalized
    if (!listOf("salatteller", "salat ", "salatbuffet").any(name::startsWith)) return ""
    return name.split(splitTopping, limit = 2).getOrNull(1)?.let { toppings.match(it) }.orEmpty()
}

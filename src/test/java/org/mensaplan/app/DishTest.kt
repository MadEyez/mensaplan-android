package org.mensaplan.app

import org.junit.Assert.*
import org.junit.Test

class DishTest {
    @Test fun explicitMenuLabels() {
        val meal = Meal("", "", "Eintopf «R/S», dazu Brot <<G+F>> «R»", false)
        assertEquals("🐄 Rind · 🐖 Schwein · 🐔 Geflügel · 🐟 Fisch", meal.badges)
        assertEquals("Eintopf,\ndazu Brot", meal.display)
        assertEquals("🌱 Vegetarisch", meal.copy(title = "Nudeln «V»").badges)
        assertEquals("", meal.copy(title = "Gemüsesuppe").badges)
    }

    @Test fun meatOrFishOverridesVegetarianSidesRegardlessOfOrderOrGrouping() {
        val meal = Meal("", "", "Reis «V», mit Hähnchen «G»", false)
        assertEquals(listOf("🐔 Geflügel"), meal.menuLabels)
        assertEquals("🐄 Rind", meal.copy(title = "Rinderbraten «R», Kartoffeln <<V>>").badges)
        assertEquals("🐖 Schwein", meal.copy(title = "Eintopf «V/S»").badges)
        assertEquals("🐟 Fisch", meal.copy(title = "Salatteller «V». Topping: Thunfisch <<F+V>>").badges)
        val mixed = meal.copy(title = "Eintopf «V, G, S», dazu Brot <<V+R>> «G/F»")
        assertEquals("🐔 Geflügel · 🐖 Schwein · 🐄 Rind · 🐟 Fisch", mixed.badges)
        assertEquals("🌱 Vegetarisch", meal.copy(title = "Reis «V», Gemüse <<V>>").badges)
        assertEquals(meal.copy(title = "Reis, mit Hähnchen «G»").key, meal.key)
    }

    @Test fun recognition() {
        val examples = mapOf(
            "Salatteller zur Wahl vom Buffet. Tagestopping heute: Hähnchenbruststreifen" to "🥗",
            "Hähnchenbruststreifen in Paprikarahmsoße" to "strips",
            "Curry-Wurst mit Pommes" to "sausage",
            "Reibekuchen mit Apfelmus" to "fritters",
            "Kartoffel-Puffer «V»" to "fritters",
            "Semmelknödel in Pilzsoße" to "dumplings",
            "Thüringer Klöße" to "dumplings",
            "Gulasch mit Klößen" to "goulash",
            "Fisch Nuggets, Kartoffeln" to "nuggets",
            "Gemüse-Nuggets" to "nuggets",
            "Cevapcici, Gemüse" to "cevapcici",
            "Gnocchi-Pfanne mit Käse" to "gnocchi",
            "Vegetarische Hirtenpfanne mit Reis" to "🥘",
            "Süsskartoffel-Würfel" to "🍠",
            "Hühnerfrikassee" to "fricassee",
            "Käsespätzle" to "spaetzle",
            "Vegetarische Lasagne" to "lasagna",
            "Gemüsebolognese" to "bolognese",
            "Tortellini mit Käsefüllung" to "tortellini",
            "Gyros-Reis-Pfanne" to "gyros",
            "Gemüsefrikadelle" to "patties",
            "Quarkkeulchen" to "quark",
            "Knödelsuppe" to "🍲",
            "Kartoffelbrei" to "mash",
            "Gemüseauflauf" to "gratin",
            "Vegane Gemüsepfanne" to "🥘",
            "Vegetarische Süßkartoffeln" to "🍠",
            "Apfelkuchen" to "🥧",
            "Currywurstsalat" to "🥗",
        )
        for ((title, icon) in examples) {
            assertEquals(title, icon, Meal("","",title,false).automatic)
            assertTrue(icon in categories.values.flatten())
        }
        assertEquals(illustrations.keys, categories.getValue("Mensagerichte").toSet())
    }
}

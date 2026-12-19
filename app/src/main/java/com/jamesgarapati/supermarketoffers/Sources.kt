package com.jamesgarapati.supermarketoffers

/**
 * Offer sources shown in the app. Each one opens the publisher's own live page,
 * so no offer data is copied or redistributed.
 * Edit this list to add, remove or re-point a source.
 */
enum class Category(val titleRes: Int) {
    PORTAL(R.string.cat_portal),
    DISCOUNTER(R.string.cat_discounter),
    SUPERMARKET(R.string.cat_supermarket),
    HYPERMARKET(R.string.cat_hypermarket),
    REGIONAL(R.string.cat_regional),
    ORGANIC(R.string.cat_organic),
    INTERNATIONAL(R.string.cat_international),
}

data class Source(
    val name: String,
    val category: Category,
    val url: String,
    /** Where the chain has stores, if not nationwide. Place names, same in every language. */
    val region: String? = null,
    /**
     * Stable key for saved favourites. Defaults to [name]; if you ever rename a store,
     * set id to the OLD name so users keep their favourites.
     */
    val id: String = name,
)

object Sources {
    val ALL = listOf(
        // Flyer portals: every chain's flyer for a postal code in one place
        Source("kaufDA", Category.PORTAL, "https://www.kaufda.de/"),
        Source("Marktguru", Category.PORTAL, "https://www.marktguru.de/"),
        Source("MeinProspekt", Category.PORTAL, "https://www.meinprospekt.de/supermaerkte"),
        Source("Discounto", Category.PORTAL, "https://www.discounto.de/Supermarkt/Prospekte/"),

        // Discounters
        Source("Aldi Nord", Category.DISCOUNTER, "https://www.aldi-nord.de/angebote.html", "Nord, West & Ost"),
        Source("Aldi Süd", Category.DISCOUNTER, "https://www.aldi-sued.de/", "Süd & West"),
        Source("Lidl", Category.DISCOUNTER, "https://www.lidl.de/"),
        Source("Netto Marken-Discount", Category.DISCOUNTER, "https://www.netto-online.de/"),
        Source("Penny", Category.DISCOUNTER, "https://www.penny.de/angebote"),
        Source("Norma", Category.DISCOUNTER, "https://www.norma-online.de/", "v. a. Süd & Ost"),

        // Supermarkets (nationwide)
        Source("REWE", Category.SUPERMARKET, "https://www.rewe.de/angebote/"),
        Source("EDEKA", Category.SUPERMARKET, "https://www.edeka.de/eh/angebote.jsp"),
        Source("nahkauf", Category.SUPERMARKET, "https://www.nahkauf.de/"),

        // Hypermarkets / SB-Warenhäuser
        Source("Kaufland", Category.HYPERMARKET, "https://filiale.kaufland.de/angebote/aktuelle-woche.html"),
        Source("Globus", Category.HYPERMARKET, "https://www.globus.de/"),
        Source("Marktkauf", Category.HYPERMARKET, "https://www.marktkauf.de/"),
        Source("famila Nordost", Category.HYPERMARKET, "https://www.famila-nordost.de/", "Nord & Ost"),
        Source("famila Nordwest", Category.HYPERMARKET, "https://www.famila-nordwest.de/", "Nordwest"),

        // Regional chains
        Source("HIT", Category.REGIONAL, "https://www.hit.de/", "West & Süd"),
        Source("tegut", Category.REGIONAL, "https://www.tegut.com/", "Hessen, Thüringen, Bayern"),
        Source("Combi", Category.REGIONAL, "https://www.combi.de/", "Niedersachsen & Nordwest"),
        Source("Jibi", Category.REGIONAL, "https://www.jibi.de/", "Ostwestfalen"),
        Source("Konsum Leipzig", Category.REGIONAL, "https://www.konsum-leipzig.de/", "Leipzig"),
        Source("Simmel", Category.REGIONAL, "https://www.simmel.de/", "Sachsen & Bayern"),
        Source("Feneberg", Category.REGIONAL, "https://www.feneberg.de/", "Allgäu & Schwaben"),
        Source("V-Markt", Category.REGIONAL, "https://www.v-markt.de/", "Bayern"),
        Source("AEZ", Category.REGIONAL, "https://www.aez.de/", "Raum München"),

        // Organic supermarkets
        Source("Alnatura", Category.ORGANIC, "https://www.alnatura.de/"),
        Source("denn's Biomarkt", Category.ORGANIC, "https://www.denns-biomarkt.de/"),
        Source("Bio Company", Category.ORGANIC, "https://www.biocompany.de/", "Berlin, Hamburg, Dresden, Potsdam"),

        // International food
        Source("Mix Markt", Category.INTERNATIONAL, "https://www.mixmarkt.eu/"),
    )
}

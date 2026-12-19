package com.jamesgarapati.supermarketoffers

/**
 * Offer sources shown in the app. Each one opens the publisher's own live page
 * inside the app, so no offer data is copied or redistributed.
 * Edit this list to add, remove or re-point a source.
 */
data class Source(
    val name: String,
    val descriptionRes: Int,
    val url: String,
)

object Sources {
    val ALL = listOf(
        // Aggregators: all chains' flyers for a postal code in one place
        Source("kaufDA", R.string.desc_aggregator, "https://www.kaufda.de/"),
        Source("Marktguru", R.string.desc_aggregator, "https://www.marktguru.de/"),
        Source("MeinProspekt", R.string.desc_aggregator, "https://www.meinprospekt.de/"),

        // Chains: their own weekly offers
        Source("Lidl", R.string.desc_chain, "https://www.lidl.de/"),
        Source("Aldi Nord", R.string.desc_chain, "https://www.aldi-nord.de/angebote.html"),
        Source("Aldi Süd", R.string.desc_chain, "https://www.aldi-sued.de/"),
        Source("REWE", R.string.desc_chain, "https://www.rewe.de/angebote/"),
        Source("EDEKA", R.string.desc_chain, "https://www.edeka.de/eh/angebote.jsp"),
        Source("Kaufland", R.string.desc_chain, "https://filiale.kaufland.de/angebote/aktuelle-woche.html"),
        Source("Penny", R.string.desc_chain, "https://www.penny.de/angebote"),
        Source("Netto Marken-Discount", R.string.desc_chain, "https://www.netto-online.de/"),
        Source("Norma", R.string.desc_chain, "https://www.norma-online.de/"),
    )
}

package pl.michakrzycha.app.data

data class SandwichAddOn(val productQuery: String, val defaultAmountGrams: Double)

/** Common, optional toppings shown after adding bread to breakfast. */
object SandwichAddOnCatalog {
    val items = listOf(
        SandwichAddOn("Masło", 5.0),
        SandwichAddOn("Ser żółty", 20.0),
        SandwichAddOn("Szynka", 20.0),
        SandwichAddOn("Jajko gotowane", 50.0),
        SandwichAddOn("Pomidor", 30.0),
        SandwichAddOn("Ogórek", 30.0),
        SandwichAddOn("Sałata", 10.0)
    )
}

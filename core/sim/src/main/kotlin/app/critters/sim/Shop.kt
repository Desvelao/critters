package app.critters.sim

enum class Slot { Wallpaper, Decor }

/** Something to buy with coins. [color] (0xAARRGGBB) tints the room; [emoji] sits in it. */
data class ShopItem(val id: String, val slot: Slot, val cost: Int, val emoji: String, val color: Long = 0)

object Shop {
    const val MAX_DECOR = 3

    val items = listOf(
        ShopItem("wall_sky", Slot.Wallpaper, 60, "🌤", 0xFFCDE9FF),
        ShopItem("wall_meadow", Slot.Wallpaper, 60, "🌿", 0xFFD8F5C9),
        ShopItem("wall_sunset", Slot.Wallpaper, 100, "🌇", 0xFFFFD9C0),
        ShopItem("wall_night", Slot.Wallpaper, 100, "🌌", 0xFFD9D2FF),
        ShopItem("decor_plant", Slot.Decor, 40, "🪴"),
        ShopItem("decor_balloon", Slot.Decor, 40, "🎈"),
        ShopItem("decor_books", Slot.Decor, 50, "📚"),
        ShopItem("decor_lamp", Slot.Decor, 70, "🪔"),
        ShopItem("decor_teddy", Slot.Decor, 90, "🧸"),
        ShopItem("decor_flowers", Slot.Decor, 50, "🌷"),
    )

    fun byId(id: String): ShopItem? = items.firstOrNull { it.id == id }
}

/** Items to keep on display after [item] is placed, given what is [placed] now. */
fun placeItem(placed: Set<String>, item: ShopItem): Set<String> = when (item.slot) {
    Slot.Wallpaper -> placed.filter { Shop.byId(it)?.slot != Slot.Wallpaper }.toSet() + item.id
    Slot.Decor -> {
        val decor = placed.filter { Shop.byId(it)?.slot == Slot.Decor }
        if (item.id in decor) placed
        else (placed - decor.take(maxOf(0, decor.size + 1 - Shop.MAX_DECOR)).toSet()) + item.id
    }
}

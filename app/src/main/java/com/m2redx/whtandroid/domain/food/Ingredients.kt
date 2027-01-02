package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.matchesSearch
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.searchKey

/** What matters for diets and allergies. */
enum class Ingredient { MEAT, FISH, MILK, EGG, HONEY, GLUTEN, NUTS, PEANUT, SESAME, SOY }

/**
 * Why a food may not suit someone.
 *
 * @property avoided those of the user's own words that are in its name.
 */
data class FoodConflict(val ingredients: Set<Ingredient>, val avoided: List<String>)

/**
 * Null when nothing in the [name] of a food speaks against it. That is no promise: only the name is known, not the
 * recipe.
 */
fun EatingHabits.conflictWith(name: String): FoodConflict? {
    // "Yumurta" also means an omelette, which does not have it in its name.
    val (basic, others) = avoided.partition { searchKey(it) in BasicWords }
    val unwanted = diet.unwanted + allergens.map { it.ingredient } + basic.mapNotNull { BasicWords[searchKey(it)] }
    val ingredients = usualIngredients(name).filter { it in unwanted }.toSet()
    val named = others.filter { isNamed(it, name) }
    return if (ingredients.isEmpty() && named.isEmpty()) null else FoodConflict(ingredients, named)
}

/** What a food with this [name] usually has in it, as far as its words tell. */
internal fun usualIngredients(name: String): Set<Ingredient> {
    val words = searchKey(name).split(NotALetter).filter { it.isNotEmpty() }
    val found = Words.filterValues { patterns -> patterns.any { it.matches(words) } }.keys.toMutableSet()
    fun has(vararg beginnings: String) = words.any { word -> beginnings.any(word::startsWith) }

    // "Mercimek köftesi" and the like are made without meat, "soya sütü" without milk.
    if (has("cig", "mercimek", "patates", "nohut", "sebze", "bitkisel") && has("kofte", "burger")) found -= Ingredient.MEAT
    if ("sutu" in words && has("badem", "soya", "yulaf", "hindistan", "pirinc", "bitkisel")) found -= Ingredient.MILK
    if (has("hindistan")) found -= setOf(Ingredient.NUTS, Ingredient.MEAT)
    if (has("yer", "ezme") && !has("antep")) found.replace(Ingredient.NUTS, Ingredient.PEANUT, has("fistik", "fistig"))
    if (has("glutensiz")) found -= Ingredient.GLUTEN
    if (has("vejetaryen", "vegan")) found -= setOf(Ingredient.MEAT, Ingredient.FISH)
    if (has("vegan")) found -= setOf(Ingredient.MILK, Ingredient.EGG, Ingredient.HONEY)
    return found
}

private fun MutableSet<Ingredient>.replace(old: Ingredient, new: Ingredient, isMeant: Boolean) {
    if (!isMeant) return
    remove(old)
    add(new)
}

/** Short words have to match as a whole: "bal" is not in "balık". */
private fun isNamed(avoided: String, name: String): Boolean {
    val key = searchKey(avoided)
    return when {
        key.isEmpty() -> false
        key.length <= 3 -> key in searchKey(name).split(NotALetter)
        // "Patlıcan, mantar": the end of a word changes when it is used in the name of a dish.
        else -> name.matchesSearch(key) || (key.endsWith('k') && name.matchesSearch(key.dropLast(1) + 'g'))
    }
}

private val Diet?.unwanted: Set<Ingredient>
    get() = when (this) {
        null -> emptySet()
        Diet.PESCATARIAN -> setOf(Ingredient.MEAT)
        Diet.VEGETARIAN -> setOf(Ingredient.MEAT, Ingredient.FISH)
        Diet.VEGAN -> setOf(Ingredient.MEAT, Ingredient.FISH, Ingredient.MILK, Ingredient.EGG, Ingredient.HONEY)
    }

private val Allergen.ingredient: Ingredient
    get() = when (this) {
        Allergen.GLUTEN -> Ingredient.GLUTEN
        Allergen.MILK -> Ingredient.MILK
        Allergen.EGG -> Ingredient.EGG
        Allergen.NUTS -> Ingredient.NUTS
        Allergen.PEANUT -> Ingredient.PEANUT
        Allergen.FISH -> Ingredient.FISH
        Allergen.SESAME -> Ingredient.SESAME
        Allergen.SOY -> Ingredient.SOY
    }

/** Not "süt": many who do not drink it do eat cheese. */
private val BasicWords = mapOf(
    "et" to Ingredient.MEAT,
    "balik" to Ingredient.FISH,
    "deniz urunu" to Ingredient.FISH,
    "deniz urunleri" to Ingredient.FISH,
    "yumurta" to Ingredient.EGG,
    "gluten" to Ingredient.GLUTEN,
    "kuruyemis" to Ingredient.NUTS,
    "susam" to Ingredient.SESAME,
    "soya" to Ingredient.SOY,
)

private val NotALetter = Regex("[^\\p{L}]+")

/** One or two words that follow each other; a "*" stands for any ending. */
private class Pattern(text: String) {
    private val parts = text.split('+')

    fun matches(words: List<String>): Boolean = words.windowed(parts.size).any { window ->
        window.zip(parts).all { (word, part) ->
            if (part.endsWith('*')) word.startsWith(part.dropLast(1)) else word == part
        }
    }
}

/**
 * Written the way [searchKey] does, without Turkish letters. Warning once too often is better than staying silent, so
 * dishes are listed with everything that is usual in them.
 */
private val Words: Map<Ingredient, List<Pattern>> = mapOf(
    Ingredient.MEAT to
        """
        et etli etle kiyma* kusbasi* sucuk* sucug* salam* sosis* pastirma* jambon* kofte* kebap* kebab* doner*
        lahmacun* tavuk* tavug* pilic* hindi hindili biftek* bonfile* antrikot* pirzola* kuzu* dana* sigir* kavurma
        hamburger* burger* cheeseburger* karniyarik* manti mantisi biber+dolma* iskender* tantuni* kokorec* ciger*
        iskembe* kelle+paca* nugget* sinitzel* beyti* cokertme* jelatin* domuz* bacon*
        """,
    Ingredient.FISH to
        """
        balik balikli baligi somon* levrek* hamsi* ton tonlu cupra* cipura* uskumru* palamut* sardalya* karides* midye*
        kalamar* ahtapot* alabalik* lufer* istavrit* mezgit* susi* sushi* ancuez* deniz+urun*
        """,
    Ingredient.MILK to
        """
        sut* peynir* kasar* yogurt* yogurd* ayran* kefir* cacik* cacig* tereyag* krema* kaymak* dondurma* cikolata*
        latte* cappuccino* kapucino* mocha* muhallebi* puding* kazandibi* kunefe* pizza* tost* manti mantisi yayla*
        tarhana* pure* puresi* borek* boreg* gozleme* acma* pogaca* kek keki kekler* pasta pastasi biskuvi* kurabiye*
        baklava* hamburger* cheeseburger* iskender* krep* pankek* pancake* waffle* lazanya* milkshake* labne* lor lorlu
        cokelek* whey* pirinc+pilav* tiramisu* cheesecake* profiterol* magnolia* trilece* sahlep* salep*
        """,
    Ingredient.EGG to
        """
        yumurta* menemen* omlet* mayonez* borek* boreg* acma* pogaca* kek keki kekler* pasta pastasi kurabiye* krep*
        pankek* pancake* waffle* manti mantisi eriste* kofte* cilbir* tiramisu* cheesecake* profiterol* magnolia*
        trilece* revani* lazanya* sinitzel* nugget*
        """,
    Ingredient.HONEY to "bal balli bali balla",
    Ingredient.GLUTEN to
        """
        ekmek* ekmeg* lavas* simit* acma* pogaca* borek* boreg* gozleme* tost* lahmacun* pide* pizza* manti mantisi
        makarna* eriste* sehriye* noodle* spagetti* lazanya* bulgur* corba* tarhana* ezogelin* yulaf* musli* granola*
        gevrek* kofte* doner+durum* durum* hamburger* burger* cheeseburger* sandvic* kraker* biskuvi* kurabiye* kek keki
        kekler* pasta pastasi baklava* kunefe* kadayif* revani* krep* pankek* pancake* waffle* kisir* un unu unlu irmik*
        kuskus* siyez* arpa* bugday* cavdar* galeta* sinitzel* nugget* bira birasi tiramisu* cheesecake* profiterol*
        magnolia* trilece* pirinc+pilav* iskender* lokma* tulumba*
        """,
    Ingredient.NUTS to
        """
        findik* findig* badem* ceviz* fistik* fistig* kaju* pikan* baklava* kunefe* musli* granola* kuruyemis*
        nutella* pesto* marzipan* ekler*
        """,
    Ingredient.PEANUT to "yer+fistig* yer+fistik* fistik+ezme* kuruyemis* snickers*",
    Ingredient.SESAME to "susam* tahin* simit* humus* helva* hamburger* cheeseburger*",
    Ingredient.SOY to "soya* tofu* edamame* susi* sushi*",
).mapValues { (_, patterns) -> patterns.trim().split(Regex("\\s+")).map(::Pattern) }

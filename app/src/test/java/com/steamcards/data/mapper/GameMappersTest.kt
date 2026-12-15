package com.steamcards.data.mapper

import com.steamcards.data.local.entity.OwnedCardWithGame
import com.steamcards.data.remote.dto.SteamSpyGameDto
import com.steamcards.data.remote.dto.StoreAppDetailsDto
import com.steamcards.di.NetworkModule
import com.steamcards.domain.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class GameMappersTest {
    private val json = NetworkModule.provideJson()

    @Test
    fun steamSpyJson_isReadInOrderAndExtraFieldsAreIgnored() {
        val steamSpyResponse = """
            {"570":{"appid":570,"name":"Dota 2","developer":"Valve","owners":"200,000,000 .. 500,000,000",
                    "positive":2281574,"negative":558463,"price":"0","ccu":854242},
             "730":{"appid":730,"name":"Counter-Strike: Global Offensive","positive":10,"negative":0}}
        """.trimIndent()

        val games = json.decodeFromString<Map<String, SteamSpyGameDto>>(steamSpyResponse).values.toList()

        assertEquals(listOf(570, 730), games.map { it.appid })
        assertEquals("", games[1].developer)
    }

    @Test
    fun steamSpyDto_toEntity_computesRarityAndPower() {
        val dto = SteamSpyGameDto(
            appid = 730,
            name = "Counter-Strike 2",
            developer = "Valve",
            owners = "200,000,000 .. 500,000,000",
            positive = 75,
            negative = 25,
        )

        val entity = gameEntityFrom(dto, popularityRank = 2)

        assertEquals(730, entity.appId)
        assertEquals(2, entity.popularityRank)
        assertEquals("LEGENDARY", entity.rarity)
        assertEquals(75, entity.power)
        assertNull(entity.shortDescription)
        assertNull(entity.headerImageUrl)
    }

    @Test
    fun entity_toDomain_keepsAllFieldsAndReadsRarity() {
        val entity = gameEntityFrom(SteamSpyGameDto(appid = 10, name = "Petit jeu", positive = 0, negative = 0), popularityRank = 2000)
            .copy(shortDescription = "Une description", headerImageUrl = "https://exemple/header.jpg")

        val card = gameCardFrom(entity)

        assertEquals(Rarity.COMMON, card.rarity)
        assertEquals(10, card.power)
        assertEquals("Une description", card.shortDescription)
        assertEquals("https://exemple/header.jpg", card.headerImageUrl)
    }

    @Test
    fun albumRow_toDomain_keepsQuantity() {
        val game = gameEntityFrom(SteamSpyGameDto(appid = 730, name = "Counter-Strike 2"), popularityRank = 2)

        val ownedCard = ownedCardFrom(OwnedCardWithGame(game = game, quantity = 3))

        assertEquals(730, ownedCard.card.appId)
        assertEquals(Rarity.LEGENDARY, ownedCard.card.rarity)
        assertEquals(3, ownedCard.quantity)
    }

    @Test
    fun htmlEntities_areDecoded() {
        assertEquals("Tom & Jerry", decodeHtmlEntities("Tom &amp; Jerry"))
        assertEquals("Le \"meilleur\" jeu", decodeHtmlEntities("Le &quot;meilleur&quot; jeu"))
        assertEquals("C'est l'été", decodeHtmlEntities("C&#39;est l&#39;&#233;t&#xE9;"))
        assertEquals("&lt;", decodeHtmlEntities("&amp;lt;"))
        assertEquals("Texte sans entité", decodeHtmlEntities("Texte sans entité"))
    }

    @Test
    fun storeJson_withSuccessFalse_hasNoData() {
        val storeResponse = """{"1":{"success":false}}"""

        val details = json.decodeFromString<Map<String, StoreAppDetailsDto>>(storeResponse).getValue("1")

        assertFalse(details.success)
        assertNull(details.data)
    }

    @Test
    fun storeJson_readsSnakeCaseFields() {
        val storeResponse = """
            {"730":{"success":true,"data":{"type":"game","name":"Counter-Strike 2",
                "short_description":"Un jeu de tir","header_image":"https://exemple/730.jpg"}}}
        """.trimIndent()

        val data = json.decodeFromString<Map<String, StoreAppDetailsDto>>(storeResponse).getValue("730").data

        assertEquals("Un jeu de tir", data?.shortDescription)
        assertEquals("https://exemple/730.jpg", data?.headerImage)
    }

    @Test
    fun emojiEntities_areDecodedAsOneEmoji() {
        assertEquals("GG 😀", decodeHtmlEntities("GG &#128512;"))
        assertEquals("GG 😀", decodeHtmlEntities("GG &#x1F600;"))
        assertEquals("A", decodeHtmlEntities("&#X41;"))
    }

    @Test
    fun invalidEntities_areLeftAsTheyAre() {
        assertEquals("a&#0;b", decodeHtmlEntities("a&#0;b"))
        assertEquals("a&#55357;b", decodeHtmlEntities("a&#55357;b"))
        assertEquals("&#99999999999;", decodeHtmlEntities("&#99999999999;"))
    }
}

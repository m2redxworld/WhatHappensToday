package com.m2redx.whtandroid.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanPictureTest {

    @Test
    fun wordsInTheTitleDecide() {
        assertEquals(PlanPicture.PHONE, pictureFor("Annemi ara"))
        assertEquals(PlanPicture.TOOTH, pictureFor("DİŞ hekimi"))
        assertEquals(PlanPicture.CAKE, pictureFor("Ayşe’nin doğum günü"))
        assertEquals(PlanPicture.DROP, pictureFor("Su iç"))
        assertEquals(PlanPicture.BOOK, pictureFor("Kitap oku"))
        assertEquals(PlanPicture.PLATE, pictureFor("Akşam yemeği"))
    }

    @Test
    fun theBeginningOfAnotherWordDoesNot() {
        assertNull(pictureFor("Arabayı yıka"))
        assertNull(pictureFor("Dışarı çık"))
        assertNull(pictureFor("Suzan gelecek"))
        assertNull(pictureFor(""))
    }
}

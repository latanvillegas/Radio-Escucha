package studio.latanvillegas.openradio

import org.junit.Assert.*
import org.junit.Test
import studio.latanvillegas.openradio.ui.VoluntarySupport
import java.net.URI
import java.net.URLDecoder

class VoluntarySupportTest {
    @Test fun paymentDestinationIsFixedAndAmountIsChosenByContributor() {
        val uri = URI(VoluntarySupport.payPalUrl)
        assertEquals("https", uri.scheme)
        assertEquals("www.paypal.com", uri.host)
        assertEquals("/cgi-bin/webscr", uri.path)
        assertNull(uri.userInfo)
        assertNull(uri.fragment)
        val params = uri.rawQuery.split('&').associate {
            val (key, value) = it.split('=', limit = 2)
            key to URLDecoder.decode(value, "UTF-8")
        }
        assertEquals(setOf("cmd", "business", "item_name", "currency_code"), params.keys)
        assertEquals("_donations", params["cmd"])
        assertEquals("alv.oficial123@gmail.com", params["business"])
        assertEquals("OpenRadio", params["item_name"])
        assertEquals("USD", params["currency_code"])
        assertFalse(params.containsKey("amount"))
    }
}

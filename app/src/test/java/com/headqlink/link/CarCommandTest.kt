package com.headqlink.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Widget «Coche»: lo que se entiende de una frase dicha y el cuerpo de cada orden (leapmotor-api, docs/api.md). */
class CarCommandTest {
    private fun kind(s: String) = CarCommand.parse(s)?.kind

    @Test
    fun lockAndUnlock() {
        assertEquals(CarCommand.Kind.LOCK, kind("Cierra el coche"))
        assertEquals(CarCommand.Kind.LOCK, kind("bloquea las puertas"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("Abre el coche"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("desbloquéalo"))
    }

    @Test
    fun trunkGoesBeforeDoors() {
        assertEquals(CarCommand.Kind.TRUNK_OPEN, kind("Abre el maletero"))
        assertEquals(CarCommand.Kind.TRUNK_CLOSE, kind("cierra el maletero"))
        assertEquals(CarCommand.Kind.TRUNK_OPEN, kind("el portón"))
    }

    @Test
    fun climateWithTheTemperatureSaid() {
        val c = CarCommand.parse("Pon el clima a 21 grados")!!
        assertEquals(CarCommand.Kind.CLIMATE_ON, c.kind)
        assertEquals(21, c.tempC)
        assertEquals(CarCommand.TEMP_DEFAULT, CarCommand.parse("enciende el aire")!!.tempC)
        assertEquals(CarCommand.Mode.HEAT, CarCommand.parse("calienta el coche")!!.mode)
        assertEquals(CarCommand.Mode.COLD, CarCommand.parse("enfría el coche")!!.mode)
        assertEquals(CarCommand.Mode.COLD, CarCommand.parse("frío a 20")!!.mode)
        assertEquals(CarCommand.Mode.HEAT, CarCommand.parse("pon la calefacción")!!.mode)
        assertEquals(CarCommand.Mode.AUTO, CarCommand.parse("clima automático", 22, CarCommand.Mode.COLD)!!.mode)
        // Sin decir modo ni temperatura: los de la última vez.
        val last = CarCommand.parse("pon el clima", 24, CarCommand.Mode.HEAT)!!
        assertEquals(24, last.tempC)
        assertEquals(CarCommand.Mode.HEAT, last.mode)
        assertEquals(20, CarCommand.parse("pon el clima a 20", 24, CarCommand.Mode.HEAT)!!.tempC)
        // Fuera del margen del coche: al límite.
        assertEquals(CarCommand.TEMP_MAX, CarCommand.parse("clima a 40")!!.tempC)
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("Apaga el clima"))
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("quita el aire"))
        assertEquals(CarCommand.Kind.DEFROST, kind("desempaña la luna"))
    }

    @Test
    fun findTheCar() {
        assertEquals(CarCommand.Kind.FIND, kind("¿Dónde está el coche?"))
        assertEquals(CarCommand.Kind.FIND, kind("localiza el coche"))
        assertEquals(CarCommand.Kind.FIND, kind("que pite"))
    }

    @Test
    fun nonsenseIsNotACommand() {
        assertNull(CarCommand.parse("qué tiempo hace mañana"))
        assertNull(CarCommand.parse(""))
        assertNull(CarCommand.parse(null))
    }

    @Test
    fun onlyWhatOpensTheCarAsksFirst() {
        assertTrue(CarCommand(CarCommand.Kind.UNLOCK).needsConfirm())
        assertTrue(CarCommand(CarCommand.Kind.TRUNK_OPEN).needsConfirm())
        assertFalse(CarCommand(CarCommand.Kind.LOCK).needsConfirm())
        assertFalse(CarCommand(CarCommand.Kind.CLIMATE_ON).needsConfirm())
        assertFalse(CarCommand(CarCommand.Kind.FIND).needsConfirm())
    }

    @Test
    fun bodiesAndIdsAsDocumented() {
        assertEquals("110", CarCommand(CarCommand.Kind.LOCK).cmdId())
        assertEquals("{\"value\":\"lock\"}", CarCommand(CarCommand.Kind.LOCK).content("C10", Double.NaN))
        assertEquals("{\"value\":\"unlock\"}", CarCommand(CarCommand.Kind.UNLOCK).content("C10", Double.NaN))
        assertEquals("130", CarCommand(CarCommand.Kind.TRUNK_OPEN).cmdId())
        assertEquals("{\"value\":\"true\"}", CarCommand(CarCommand.Kind.TRUNK_OPEN).content("C10", Double.NaN))
        assertEquals("{\"value\":\"false\"}", CarCommand(CarCommand.Kind.TRUNK_CLOSE).content("C10", Double.NaN))
        assertEquals("120", CarCommand(CarCommand.Kind.FIND).cmdId())
        assertEquals("170", CarCommand(CarCommand.Kind.CLIMATE_OFF).cmdId())
        assertEquals("{\"operate\":\"off\"}", CarCommand(CarCommand.Kind.CLIMATE_OFF).content("C10", Double.NaN))
        assertTrue(CarCommand(CarCommand.Kind.CLIMATE_OFF).content("T03", Double.NaN).contains("\"operate\":\"off\""))
        // 21 °C con 30 dentro: enfría; con 10 dentro: calienta.
        assertTrue(CarCommand(CarCommand.Kind.CLIMATE_ON, 21).content("C10", 30.0).contains("\"mode\":\"cold\""))
        assertTrue(CarCommand(CarCommand.Kind.CLIMATE_ON, 21).content("C10", 10.0).contains("\"mode\":\"hot\""))
        assertTrue(CarCommand(CarCommand.Kind.CLIMATE_ON, 21).content("C10", 10.0).contains("\"temperature\":\"21\""))
        assertTrue(CarCommand(CarCommand.Kind.DEFROST).content("C10", Double.NaN).contains("\"wshld\":\"1\""))
        // Frío y calefacción, manuales; automático, «operate» auto.
        val cold = CarCommand(CarCommand.Kind.CLIMATE_ON, 20, CarCommand.Mode.COLD).content("C10", 10.0)
        assertTrue(cold.contains("\"mode\":\"cold\"") && cold.contains("\"operate\":\"manual\""))
        val heat = CarCommand(CarCommand.Kind.CLIMATE_ON, 24, CarCommand.Mode.HEAT).content("C10", 30.0)
        assertTrue(heat.contains("\"mode\":\"hot\"") && heat.contains("\"temperature\":\"24\""))
        assertTrue(CarCommand(CarCommand.Kind.CLIMATE_ON, 22, CarCommand.Mode.AUTO).content("C10", Double.NaN).contains("\"operate\":\"auto\""))
    }

    @Test
    fun onlyTheseCommandsCanBeSent() {
        assertEquals(listOf("110", "120", "130", "170", "192", "190", "160", "230"), LeapApi.COMMANDS)
    }

    @Test
    fun warmTheBatteryForTheCharger() {
        // 11-11, «Batería caliente para el cargador»: orden 160 de leapmotor-mate y leapmotor-ha (sin probar en el coche).
        val on = CarCommand(CarCommand.Kind.BATTERY_HEAT_ON)
        val off = CarCommand(CarCommand.Kind.BATTERY_HEAT_OFF)
        assertEquals("160", on.cmdId())
        assertEquals("160", off.cmdId())
        assertEquals("{\"value\":\"ptcon\"}", on.content("C10", Double.NaN))
        assertEquals("{\"value\":\"ptcoff\"}", off.content("C10", Double.NaN))
        assertEquals("{\"value\":\"ptcon\"}", on.content("T03", 5.0))
        // La manda la app sola (con aviso y «Cancelar»): no pide confirmación.
        assertFalse(on.needsConfirm())
        assertFalse(off.needsConfirm())
        // Ni la voz ni el widget la piden: «calienta el coche» sigue siendo el clima.
        assertEquals(CarCommand.Kind.CLIMATE_ON, kind("calienta el coche"))
        assertEquals(CarCommand.Kind.CLIMATE_ON, kind("calienta la batería"))
        assertNull(CarCommand.fromButton("heat"))
    }

    @Test
    fun unlockTheChargingCable() {
        // 29-10, LPMFF: soltar el conector al acabar la carga (orden 192 de leapmotor-ha).
        val c = CarCommand(CarCommand.Kind.CABLE_UNLOCK)
        assertEquals("192", c.cmdId())
        assertEquals("{\"operation\":\"unlock\"}", c.content("C10", Double.NaN))
        assertTrue(c.needsConfirm())
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, CarCommand.fromButton("cable")!!.kind)
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, kind("Desbloquea el cable"))
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, kind("suelta el cable de carga"))
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, kind("unlock the charging cable"))
        // Sin «cable», lo de siempre.
        assertEquals(CarCommand.Kind.UNLOCK, kind("desbloquea el coche"))
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("quita el aire"))
    }

    @Test
    fun autoIsTheCarNotTheClimate() {
        // #151: «apri l'auto» / «chiudi l'auto» encendían el clima porque «auto» se leía como «clima automático».
        assertEquals(CarCommand.Kind.UNLOCK, kind("Apri l'auto"))
        assertEquals(CarCommand.Kind.LOCK, kind("Chiudi l'auto"))
        // La voz entiende a veces «chiedi» por «chiudi».
        assertEquals(CarCommand.Kind.LOCK, kind("chiedi l'auto"))
        assertEquals(CarCommand.Kind.LOCK, kind("chiedi la macchina"))
        assertEquals(CarCommand.Kind.LOCK, kind("chiudere l'auto"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("aprire l'auto"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("Öffne das Auto"))
        assertEquals(CarCommand.Kind.LOCK, kind("Schließ das Auto ab"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("Schließ das Auto auf"))
        assertEquals(CarCommand.Kind.LOCK, kind("Mach das Auto zu"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("abre o carro"))
        assertEquals(CarCommand.Kind.LOCK, kind("tranca o carro"))
        // El modo automático sigue entendiéndose cuando se habla del clima.
        assertEquals(CarCommand.Mode.AUTO, CarCommand.parse("clima automático", 22, CarCommand.Mode.HEAT)!!.mode)
        assertEquals(CarCommand.Mode.AUTO, CarCommand.parse("pon el clima en auto", 22, CarCommand.Mode.HEAT)!!.mode)
        assertEquals(CarCommand.Mode.AUTO, CarCommand.parse("Klima auf Automatik", 22, CarCommand.Mode.HEAT)!!.mode)
        // «Clima dell'auto» no cambia el modo guardado.
        assertEquals(CarCommand.Mode.HEAT, CarCommand.parse("accendi il clima dell'auto", 22, CarCommand.Mode.HEAT)!!.mode)
    }

    @Test
    fun italianGermanAndPortuguese() {
        assertEquals(CarCommand.Kind.TRUNK_OPEN, kind("apri il bagagliaio"))
        assertEquals(CarCommand.Kind.TRUNK_CLOSE, kind("chiudi il bagagliaio"))
        assertEquals(CarCommand.Kind.TRUNK_OPEN, kind("Kofferraum öffnen"))
        assertEquals(CarCommand.Kind.TRUNK_CLOSE, kind("mach den Kofferraum zu"))
        assertEquals(CarCommand.Kind.TRUNK_OPEN, kind("abre o porta-malas"))
        assertEquals(CarCommand.Kind.CLIMATE_ON, kind("accendi il clima a 21"))
        assertEquals(21, CarCommand.parse("accendi il clima a 21")!!.tempC)
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("spegni il clima"))
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("Klima aus"))
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("desliga o ar condicionado"))
        assertEquals(CarCommand.Mode.HEAT, CarCommand.parse("riscalda l'auto")!!.mode)
        assertEquals(CarCommand.Mode.COLD, CarCommand.parse("Auto kühlen auf 20 Grad")!!.mode)
        assertEquals(CarCommand.Kind.DEFROST, kind("sbrina il parabrezza"))
        assertEquals(CarCommand.Kind.FIND, kind("dov'è l'auto"))
        assertEquals(CarCommand.Kind.FIND, kind("Wo ist mein Auto"))
        assertEquals(CarCommand.Kind.FIND, kind("onde está o carro"))
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, kind("sblocca il cavo di ricarica"))
        assertEquals(CarCommand.Kind.CABLE_UNLOCK, kind("Ladekabel entriegeln"))
        // El castellano no cambia: «fecha» no es una orden.
        assertEquals(null, kind("qué fecha es hoy"))
    }

    @Test
    fun climateAtMaxAndRecirculation() {
        // #229: «al máximo» es el ventilador a 7 (manual) y, con frío o calor, la temperatura del todo.
        val hot = CarCommand.parse("riscaldamento al massimo con ricircolo")!!
        assertEquals("{\"circle\":\"in\",\"mode\":\"hot\",\"operate\":\"manual\",\"position\":\"all\",\"temperature\":\"32\",\"windlevel\":\"7\",\"wshld\":\"0\"}", hot.content("T03", 5.0))
        val cold = CarCommand.parse("frío al máximo")!!
        assertEquals(CarCommand.TEMP_MIN, cold.tempC)
        assertTrue(cold.maxFan)
        assertFalse(cold.recirculate)
        val max = CarCommand.parse("clima al massimo", 23, CarCommand.Mode.AUTO)!!
        assertEquals(23, max.tempC)
        assertTrue(max.content("C10", 10.0).contains("\"mode\":\"hot\",\"operate\":\"manual\""))
        assertTrue(max.content("C10", 10.0).contains("\"windlevel\":\"7\""))
        assertEquals(21, CarCommand.parse("clima a 21 al máximo")!!.tempC)
        assertTrue(CarCommand.parse("Klima auf maximal")!!.maxFan)
        assertTrue(CarCommand.parse("Umluft an")!!.recirculate)
        assertTrue(CarCommand.parse("ricircolo")!!.recirculate)
        assertEquals(CarCommand.Kind.CLIMATE_OFF, kind("spegni il clima"))
        assertFalse(CarCommand.parse("spegni il ricircolo")!!.recirculate)
        assertEquals(CarCommand.Kind.DEFROST, kind("clima al massimo sul vetro"))
        assertEquals(CarCommand.Kind.UNLOCK, kind("apri il vetro"))
        // Sin pedirlo, todo como antes.
        assertTrue(CarCommand.parse("clima a 21")!!.content("C10", 10.0).contains("\"circle\":\"out\",\"mode\":\"hot\",\"operate\":\"auto\""))
        assertFalse(CarCommand.parse("climatizzatore")!!.maxFan)
    }

    @Test
    fun windowsByVoice() {
        // #168: abrir pide confirmación; cerrar va directo.
        val open = CarCommand.parse("abre las ventanillas")!!
        assertEquals(CarCommand.Kind.WINDOWS_OPEN, open.kind)
        assertEquals(100, open.openPct)
        assertTrue(open.needsConfirm())
        assertEquals("230", open.cmdId())
        assertEquals("{\"value\":\"10\"}", open.content("C10", Double.NaN))
        assertEquals("{\"value\":\"100\"}", open.content("T03", Double.NaN))
        val close = CarCommand.parse("chiudi i finestrini")!!
        assertEquals(CarCommand.Kind.WINDOWS_CLOSE, close.kind)
        assertEquals("{\"value\":\"0\"}", close.content("C10", Double.NaN))
        assertEquals(false, close.needsConfirm())
        assertEquals(50, CarCommand.parse("apri i finestrini a metà")!!.openPct)
        assertEquals("{\"value\":\"5\"}", CarCommand.parse("Fenster halb öffnen")!!.content("B10", Double.NaN))
        assertEquals(20, CarCommand.parse("ventila un po' i finestrini")!!.openPct)
        assertEquals(CarCommand.Kind.WINDOWS_OPEN, kind("baja las ventanillas"))
        assertEquals(CarCommand.Kind.WINDOWS_CLOSE, kind("sube las ventanillas"))
        assertEquals(CarCommand.Kind.WINDOWS_CLOSE, kind("close the windows"))
        assertEquals(CarCommand.Kind.WINDOWS_OPEN, kind("abre os vidros"))
        // Lo de antes sigue igual.
        assertEquals(CarCommand.Kind.UNLOCK, kind("apri l'auto"))
        assertEquals(CarCommand.Kind.LOCK, kind("chiudi l'auto"))
        assertEquals(CarCommand.Kind.DEFROST, kind("desempaña la luna"))
    }
}

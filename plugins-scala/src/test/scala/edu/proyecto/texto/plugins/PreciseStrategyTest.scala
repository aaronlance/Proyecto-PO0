package edu.proyecto.texto.plugins

import edu.proyecto.texto.api.{Context, MetricsSnapshot, PluginInfo, ProcessingMode, Result}
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PreciseStrategyTest:

  private val strategy = PreciseStrategy()

  private def analyze(text: String) = strategy.execute(text).toOptional.orElseThrow()

  @Test def topWordsOrdenaPorFrecuenciaYLuegoAlfabetico(): Unit =
    val r = analyze("gato perro gato casa gato perro")
    assertEquals("gato", r.topWords.get(0).word)
    assertEquals(3, r.topWords.get(0).count)
    assertEquals("perro", r.topWords.get(1).word)
    assertEquals("casa", r.topWords.get(2).word)

  @Test def ignoraStopwordsYPalabrasCortas(): Unit =
    val words = PreciseStrategy.topWords(List("que", "el", "de", "casa", "casa"))
    assertEquals(1, words.size)
    assertEquals("casa", words.head.word)

  @Test def siempreDevuelveComoMaximoCincoPalabras(): Unit =
    val r = analyze("uno dos tres cuatro cinco seis siete ocho")
    assertEquals(PreciseStrategy.TopN, r.topWords.size)

  @Test def silabasEnEspanol(): Unit =
    assertEquals(1, PreciseStrategy.syllables("sol"))
    assertEquals(3, PreciseStrategy.syllables("casita"))
    assertEquals(1, PreciseStrategy.syllables("pie"))      // diptongo
    assertEquals(2, PreciseStrategy.syllables("leer"))     // hiato de vocales fuertes
    assertEquals(2, PreciseStrategy.syllables("días"))     // hiato con vocal débil acentuada: dí-as
    assertEquals(1, PreciseStrategy.syllables("xyz"))      // mínimo una sílaba

  @Test def nivelesDeLegibilidad(): Unit =
    assertEquals(ReadingLevel.VeryEasy, ReadingLevel.fromScore(95))
    assertEquals(ReadingLevel.Normal, ReadingLevel.fromScore(65))
    assertEquals(ReadingLevel.Hard, ReadingLevel.fromScore(35))
    assertEquals(ReadingLevel.VeryHard, ReadingLevel.fromScore(-10))
    assertEquals("normal", ReadingLevel.Normal.label)

  @Test def legibilidadPresenteSoloSiHayPalabras(): Unit =
    assertTrue(analyze("El gato come pescado. El perro duerme.").readability.isPresent)
    assertTrue(analyze("123 456").readability.isEmpty)
    assertTrue(analyze("").readability.isEmpty)

  @Test def contadoresBasicos(): Unit =
    val r = analyze("Hola mundo. Adiós!\nSegunda línea")
    assertEquals(5, r.words)
    assertEquals(2, r.lines)
    assertEquals(2, r.sentences)

  @Test def textoNuloEsUnFallo(): Unit =
    assertInstanceOf(classOf[Result.Failure[?]], strategy.execute(null))

  @Test def soportaSoloTextosDentroDelLimite(): Unit =
    assertTrue(strategy.supports(Context.of("x", ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)))
    assertFalse(strategy.supports(Context(PreciseStrategy.MaxChars + 1, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)))

  @Test def tieneAnotacionDePluginEnScala(): Unit =
    val info = classOf[PreciseStrategy].getAnnotation(classOf[PluginInfo])
    assertEquals("precise", info.id)
    assertEquals("Scala", info.language)

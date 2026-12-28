package com.example.util

import org.junit.Assert.*
import org.junit.Test

class PassCodeParserTest {
    @Test fun exactTokenNormalized() = assertEquals("7K9X2", PassCodeParser.parse(" 7k9x2 "))
    @Test fun plainMorseRoundTrip() = assertEquals("7K9X2", PassCodeParser.parse(MorseCodeHelper.textToMorseRaw("7K9X2")))
    @Test fun printedMorseRoundTrip() = assertEquals("7K9X2", PassCodeParser.parse(MorseCodeHelper.textToMorseDisplay("7K9X2")))
    @Test fun labeledMorseRoundTrip() = assertEquals("7K9X2", PassCodeParser.parse("Morse: ${MorseCodeHelper.textToMorseRaw("7K9X2")}"))
    @Test fun acceptsOfficialTicketUrl() = assertEquals("7K9X2", PassCodeParser.parse("https://eventpass.app/ticket/7K9X2"))
    @Test fun acceptsCustomTicketUrl() = assertEquals("7K9X2", PassCodeParser.parse("eventpass://ticket/7K9X2"))
    @Test fun acceptsLabeledCode() = assertEquals("7K9X2", PassCodeParser.parse("Pass Code: 7K9X2"))
    @Test fun acceptsCodeOnNextLine() = assertEquals("7K9X2", PassCodeParser.parse("ADMISSION TOKEN\n7K9X2"))
    @Test fun acceptsRepeatedSameCode() = assertEquals("7K9X2", PassCodeParser.parse("Token: 7K9X2\nPass Code: 7K9X2"))
    @Test fun rejectsAmbiguousDocument() = assertNull(PassCodeParser.parse("Token: 7K9X2\nPass Code: 8P7T3"))
    @Test fun rejectsNumericDatabaseId() = assertNull(PassCodeParser.parse("1234"))
    @Test fun rejectsUnknownHost() = assertNull(PassCodeParser.parse("https://example.com/ticket/7K9X2"))
    @Test fun rejectsMalformedMorse() = assertNull(PassCodeParser.parse(MorseCodeHelper.textToMorseRaw("7K9X2") + " ......"))
    @Test fun rejectsIncidentalWord() = assertNull(PassCodeParser.parse("Reference invoice 7K9X2 received"))
    @Test fun rejectsEmptyOrOverlong() {
        assertNull(PassCodeParser.parse(""))
        assertNull(PassCodeParser.parse("A".repeat(4097)))
    }
}

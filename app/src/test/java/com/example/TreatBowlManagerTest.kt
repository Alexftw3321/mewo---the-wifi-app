package com.example

import com.example.treats.TreatBowlManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

class TreatBowlManagerTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun utcTime(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun firstRunDuringDayInitializesRandomNextDecayWithoutDroppingHappiness() {
        val now = utcTime(2026, Calendar.NOVEMBER, 29, 12, 0)
        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 65,
            nextDecayAtMs = 0L,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = now,
            random = Random(42),
            timeZone = utc
        )

        assertEquals(65, step.happiness)
        assertFalse(step.shouldSendLowNotification)
        assertFalse(step.shouldSendEmptyNotification)
        assertTrue(step.changed)
        val delta = step.nextDecayAtMs - now
        assertTrue(delta in TreatBowlManager.MIN_DECAY_DELAY_MS..TreatBowlManager.MAX_DECAY_DELAY_MS)
    }

    @Test
    fun beforeDueTimeNoDecayOccurs() {
        val now = utcTime(2026, Calendar.NOVEMBER, 29, 14, 0)
        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 70,
            nextDecayAtMs = now + 60_000L,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = now,
            random = Random(7),
            timeZone = utc
        )

        assertEquals(70, step.happiness)
        assertFalse(step.changed)
        assertFalse(step.shouldSendLowNotification)
        assertFalse(step.shouldSendEmptyNotification)
    }

    @Test
    fun droppingFromFullToNinetyDoesNotTriggerAlertBeforeFortyPercent() {
        val now = utcTime(2026, Calendar.NOVEMBER, 29, 15, 0)
        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 100,
            nextDecayAtMs = now - 500L,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = now,
            random = Random(123),
            timeZone = utc
        )

        assertTrue(step.happiness in 82..90)
        assertFalse(step.shouldSendLowNotification)
        assertFalse(step.shouldSendEmptyNotification)
    }

    @Test
    fun fortyPercentThresholdTriggersHungryReminderOnce() {
        val now = utcTime(2026, Calendar.NOVEMBER, 29, 16, 0)
        val lowStep = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 48,
            nextDecayAtMs = now - 1_000L,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = now,
            random = Random(11),
            timeZone = utc
        )

        assertTrue(lowStep.happiness in 1..TreatBowlManager.LOW_BOWL_THRESHOLD)
        assertTrue(lowStep.shouldSendLowNotification)
        assertFalse(lowStep.shouldSendEmptyNotification)
    }

    @Test
    fun nightTimePausesDecayAndReschedulesToMorning() {
        val nightNow = utcTime(2026, Calendar.NOVEMBER, 29, 23, 30)
        assertTrue(TreatBowlManager.isNightTime(nightNow, timeZone = utc))

        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 80,
            nextDecayAtMs = nightNow - 60_000L,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = nightNow,
            random = Random(19),
            timeZone = utc
        )

        assertEquals(80, step.happiness)
        assertFalse(step.shouldSendLowNotification)
        assertFalse(step.shouldSendEmptyNotification)
        assertFalse(TreatBowlManager.isNightTime(step.nextDecayAtMs, timeZone = utc))
        assertTrue(step.nextDecayAtMs >= utcTime(2026, Calendar.NOVEMBER, 30, 7, 0))
    }

    @Test
    fun overnightCatchUpSkipsNightHoursAndPreservesTreats() {
        val lateEvening = utcTime(2026, Calendar.NOVEMBER, 29, 21, 58)
        val earlyMorning = utcTime(2026, Calendar.NOVEMBER, 30, 7, 1)

        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 95,
            nextDecayAtMs = lateEvening,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = earlyMorning,
            random = Random(25),
            timeZone = utc
        )

        // Only the 21:58 step runs; 22:00-07:00 is skipped so the bowl is still ~80%
        assertTrue("Expected treats preserved overnight, got ${step.happiness}", step.happiness >= 75)
        assertFalse(TreatBowlManager.isNightTime(step.nextDecayAtMs, timeZone = utc))
    }

    @Test
    fun catchUpEmptiesBowlAndTriggersNotificationOnlyOnce() {
        val start = utcTime(2026, Calendar.NOVEMBER, 29, 8, 0)
        val longLater = utcTime(2026, Calendar.NOVEMBER, 29, 18, 0) // 10 daytime hours later
        val emptyStep = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 65,
            nextDecayAtMs = start,
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = longLater,
            random = Random(99),
            timeZone = utc
        )

        assertEquals(0, emptyStep.happiness)
        assertTrue(emptyStep.emptyNotified)
        assertTrue(emptyStep.shouldSendEmptyNotification)
        assertTrue(emptyStep.changed)

        val repeatCheck = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = emptyStep.happiness,
            nextDecayAtMs = emptyStep.nextDecayAtMs,
            alreadyLowNotified = emptyStep.lowNotified,
            alreadyEmptyNotified = emptyStep.emptyNotified,
            nowMs = longLater + 300_000L,
            random = Random(99),
            timeZone = utc
        )

        assertEquals(0, repeatCheck.happiness)
        assertFalse(repeatCheck.shouldSendEmptyNotification)
        assertFalse(repeatCheck.changed)
    }

    @Test
    fun randomDecayDelaysVaryAndAreNotFixedOneMinute() {
        val random = Random(1234)
        val delays = (1..12).map { TreatBowlManager.randomDelayMs(random) }
        assertTrue(delays.distinct().size > 4)
        assertTrue(delays.all { it in TreatBowlManager.MIN_DECAY_DELAY_MS..TreatBowlManager.MAX_DECAY_DELAY_MS })
        assertTrue(delays.none { it == 60_000L })
    }

    @Test
    fun formatTimeAmPmFormatsMidnightNoonAndCustomMinutes() {
        assertEquals("12:00 AM", TreatBowlManager.formatTimeAmPm(0))
        assertEquals("7:15 AM", TreatBowlManager.formatTimeAmPm(7 * 60 + 15))
        assertEquals("12:00 PM", TreatBowlManager.formatTimeAmPm(12 * 60))
        assertEquals("10:30 PM", TreatBowlManager.formatTimeAmPm(22 * 60 + 30))
    }

    @Test
    fun customOvernightSchedulePausesAndResumesAtConfiguredMinutes() {
        val stopAt = 21 * 60 + 30 // 9:30 PM
        val startAt = 8 * 60 + 15 // 8:15 AM

        assertFalse(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 29, 21, 29),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )
        assertTrue(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 29, 21, 30),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )
        assertTrue(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 30, 8, 14),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )
        assertFalse(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 30, 8, 15),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )

        val step = TreatBowlManager.computeTreatDecayStep(
            currentHappiness = 75,
            nextDecayAtMs = utcTime(2026, Calendar.NOVEMBER, 29, 21, 25),
            alreadyLowNotified = false,
            alreadyEmptyNotified = false,
            nowMs = utcTime(2026, Calendar.NOVEMBER, 30, 8, 10),
            sleepStartMinutes = stopAt,
            sleepEndMinutes = startAt,
            random = Random(31),
            timeZone = utc
        )
        assertEquals(75, step.happiness)
        assertTrue(step.nextDecayAtMs >= utcTime(2026, Calendar.NOVEMBER, 30, 8, 15))
    }

    @Test
    fun sameDayQuietWindowAndEqualStartEndBehaveCorrectly() {
        val stopAt = 13 * 60 // 1:00 PM
        val startAt = 16 * 60 + 30 // 4:30 PM

        assertTrue(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 29, 14, 0),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )
        assertFalse(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 29, 17, 0),
                sleepStartMinutes = stopAt,
                sleepEndMinutes = startAt,
                timeZone = utc
            )
        )

        // Equal start and end disables quiet hours
        assertFalse(
            TreatBowlManager.isNightTime(
                nowMs = utcTime(2026, Calendar.NOVEMBER, 29, 14, 0),
                sleepStartMinutes = 12 * 60,
                sleepEndMinutes = 12 * 60,
                timeZone = utc
            )
        )
    }
}

package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.common.weather.WeatherClock;
import net.sevenstars.middleearth.common.weather.WeatherFronts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The global weather turns the sky in about half a minute (faster from /weather), and each front keeps one id over
 * its life so the sky can ease fronts in and out.
 */
public class WeatherPaceTests {
    private static final Logger LOG = LoggerFactory.getLogger("WeatherPaceTests");

    // seconds for the cloud to go from 5% to 95% of a change
    private static double skyTurn(boolean thunder, boolean snow, boolean commanded, boolean clearing) {
        int build = WeatherClock.buildTicks(thunder, snow, commanded);
        float from = clearing ? 1 : 0, to = clearing ? 0 : 1;
        WeatherClock c = WeatherClock.settled(from, thunder ? from : 0).next(0, to, thunder ? to : 0, build);
        long a = -1, b = -1;
        for (long t = 0; t < build * 4L; t++) {
            float k = c.at(t).cloudK();
            if (a < 0 && k >= 0.05f) a = t;
            if (k >= 0.95f) { b = t; break; }
        }
        return (b - a) / 20.0;
    }

    @GameTest
    public void skyTurnsInAboutHalfAMinute(TestContext ctx) {
        double rain = skyTurn(false, false, false, false), storm = skyTurn(true, false, false, false),
                clear = skyTurn(false, false, false, true), cmd = skyTurn(false, false, true, false);
        LOG.info("Sky turn (5-95% cloud): rain {} s, storm {} s, clearing {} s, /weather rain {} s", rain, storm, clear, cmd);
        ctx.assertTrue(rain >= 15 && rain <= 40, "rain sky turn " + rain + " s");
        ctx.assertTrue(storm >= 15 && storm <= 40, "storm sky turn " + storm + " s");
        ctx.assertTrue(clear >= 15 && clear <= 45, "clearing sky turn " + clear + " s");
        ctx.assertTrue(cmd >= 5 && cmd < rain, "/weather sky turn " + cmd + " s");
        ctx.complete();
    }

    @GameTest
    public void frontsKeepTheirIds(TestContext ctx) {
        int checked = 0;
        for (int i = 0; i < 40; i++) {
            double x = 20000 + i * 9000, z = 30000 + (i % 7) * 11000;
            long t = 100000L + i * 7919L;
            List<WeatherFronts.Front> a = WeatherFronts.near(x, z, 16000, t), b = WeatherFronts.near(x, z, 16000, t + 200);
            Set<Long> ids = new HashSet<>();
            for (WeatherFronts.Front f : a) ctx.assertTrue(ids.add(f.id()), "two fronts share an id");
            for (WeatherFronts.Front f : b) if (ids.contains(f.id())) checked++;
        }
        LOG.info("Fronts still there 10 s later with the same id: {}", checked);
        ctx.assertTrue(checked > 0, "no front kept its id over 10 s");
        ctx.complete();
    }
}

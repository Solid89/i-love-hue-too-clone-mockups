package com.madder.game

import android.app.Activity
import android.app.Application
import android.content.Context
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import madder.*

class MadderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Only when a Play Console project id has been filled in (games_ids.xml); until then the game never touches Play Games.
        if (GamesReporter.configured(this)) try { PlayGamesSdk.initialize(this) } catch (_: Throwable) {}
    }
}

/** What the game needs from a games service. The real one is Play Games; tests use a fake. */
interface GamesClient {
    val signedIn: Boolean
    fun setProgress(consoleId: String, done: Boolean, steps: Int)
    fun submitScore(consoleId: String, score: Long)
    fun showAchievements()
}

/** Reports achievements and scores, and remembers what it already told the service so it only sends what grew. */
class GamesReporter(private val context: Context, private val client: GamesClient, private val idFor: (String) -> String) {
    private val prefs = context.getSharedPreferences("madder.games", Context.MODE_PRIVATE)

    fun report(e: Engine, pl: Player) {
        if (!client.signedIn) return
        for (st in e.achievements(pl)) {
            val id = idFor(st.def.id)
            if (id.isBlank()) continue
            val key = "a.${st.def.id}"
            val before = prefs.getFloat(key, 0f)
            if (st.percent.toFloat() > before) {
                client.setProgress(id, st.done, minOf(st.value, st.def.goal))
                prefs.edit().putFloat(key, st.percent.toFloat()).apply()
            }
        }
        for ((name, score) in e.leaderboardScores(pl)) {
            val id = idFor(name)
            if (id.isBlank()) continue
            if (score > prefs.getInt("s.$name", 0)) {
                client.submitScore(id, score.toLong())
                prefs.edit().putInt("s.$name", score).apply()
            }
        }
    }

    /** The Play Console id for a game id, from games_ids.xml. Blank means not set up. */
    companion object {
        fun consoleIds(c: Context): (String) -> String = { id ->
            val res = c.resources
            val n = res.getIdentifier("gp_" + id.replace('.', '_'), "string", c.packageName)
            if (n == 0) "" else res.getString(n)
        }
        fun configured(c: Context): Boolean = c.getString(R.string.game_services_project_id).isNotBlank()
    }
}

/** The real Play Games client. It does nothing at all until a project id is filled in. */
class PlayGamesClient(private val activity: Activity) : GamesClient {
    @Volatile override var signedIn = false; private set

    fun start(onChange: (Boolean) -> Unit) {
        if (!GamesReporter.configured(activity)) return
        try {
            PlayGames.getGamesSignInClient(activity).isAuthenticated.addOnCompleteListener { t ->
                signedIn = t.isSuccessful && t.result.isAuthenticated
                onChange(signedIn)
            }
        } catch (_: Throwable) {}
    }

    override fun setProgress(consoleId: String, done: Boolean, steps: Int) {
        try {
            val a = PlayGames.getAchievementsClient(activity)
            if (done) a.unlock(consoleId) else a.setSteps(consoleId, steps)
        } catch (_: Throwable) {}
    }

    override fun submitScore(consoleId: String, score: Long) {
        try { PlayGames.getLeaderboardsClient(activity).submitScore(consoleId, score) } catch (_: Throwable) {}
    }

    override fun showAchievements() {
        try {
            PlayGames.getAchievementsClient(activity).achievementsIntent.addOnSuccessListener { activity.startActivityForResult(it, 9001) }
        } catch (_: Throwable) {}
    }
}

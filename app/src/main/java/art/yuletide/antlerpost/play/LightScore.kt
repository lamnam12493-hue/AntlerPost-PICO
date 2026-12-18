package art.yuletide.antlerpost.play

import kotlin.math.*

/** Slow, shared cues for a toy theatre. The sunless sky and the eye's
 * adaptation follow phrases. Only a window and its pool follow a note. */
internal class LightScore(private val p:Post){
    var stage=.0; private set
    var bloom=.0; private set
    var hearth=.0; private set
    var aurora=.0; private set
    var train=.0; private set
    var track=.0; private set
    var stars=.0; private set
    val pools=DoubleArray(8)
    private var clock=.0
    private var night=.0
    // The thresholds have no connection to frame rate or the audio gain.
    fun reset(){
        clock=p.time
        stage=.0;bloom=.0;hearth=.0;aurora=.0;train=.0;track=.0
        stars=.0;night=.0;pools.fill(.0)
    }
    fun update(){
        val dt=(p.time-clock).coerceIn(.0,1.0)
        clock=p.time
        val t=p.songTime
        val playing=p.inConcert
        stage=if(playing)smooth((t+.028)/1.84)*(1-smooth((t-11.42)/1.64)) else .0
        bloom=if(playing)smooth((t-4.97)/1.68)*(1-smooth((t-11.22)/1.66)) else .0
        // Fade up the landscape slowly for each arrival, never on every hit.
        night+=(p.order.size/8.0-night)*(1-exp(-dt*2.9))
        stars=night
        hearth=if(p.finale==Finale.HEARTH)bloom else .0
        aurora=if(p.finale==Finale.AURORA)bloom else .0
        train=if(p.finale==Finale.TRAIN)bloom else .0
        track=smooth((t-5.16)/5.68)
        for(i in pools.indices){
            val floor=if(p.lit[i]).51+.058*hearth else .0
            val goal=if(p.lit[i])min(1.0,floor+.52*p.skyScore.level[i]+
                (if(i==p.singer).18*pulse(p.lastNote,.91) else .0)) else .0
            val speed=if(goal>pools[i])11.4 else 3.12
            pools[i]+=(goal-pools[i])*(1-exp(-dt*speed))
        }
    }
    // Linear colour multipliers. The same light groups are used by both renderers.
    val lamps get()=1.0+.032*hearth
    val haze get()=1.0+.036*aurora
    val curtain get()=1.0+.066*aurora-.019*hearth+.022*train
    val music get()=1.0-.083*bloom
}

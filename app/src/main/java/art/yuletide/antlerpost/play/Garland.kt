package art.yuletide.antlerpost.play

import kotlin.math.*

/** Left/right is enough to receive the object. A second matching test
 * rewards the relative pauses, independent of the first tap or hand used.
 * No microphone or clock synchronisation is needed. */
internal class Garland(private val game:Post,private val mail:SnowMail){
    companion object {
        val names=listOf("红手套","毛线球","星星铃","暖灯笼","羽毛信","小冰鞋")
        val hook=List(6){V((2.5-it)*.0756,-.18399+.00603*cos(it*2.19),.4921)}
        val sock=V(.317,.015,.504)
        private val notes=doubleArrayOf(.749154,.890899,1.0,1.12246,1.33484,1.49831)
        private val carol=intArrayOf(0,1,2,4,3,2,1,0,3,4,5,4,2,3,1,2,5,4,3,2,4,5)
        private val beats=doubleArrayOf(.0,.23,.46,.89,1.13,1.38,1.64,1.89,2.29,2.54,2.77,3.01,3.39,3.62,3.86,4.1,4.33,4.54,4.75,4.97,5.19,5.43)

        fun inStep(song:BellSong,gaps:DoubleArray):Boolean{
            val n=song.gaps.length
            if(n<2||gaps.size<n)return false
            var actual=.0
            var written=.0
            for(i in 0 until n){
                val d=gaps[i]
                if(!d.isFinite()||d<.104||d>1.63)return false
                actual+=d;written+=song.gap(i)
            }
            val tempo=actual/written
            if(tempo !in .48..2.03)return false
            var err=.0
            for(i in 0 until n){
                val d=gaps[i]/tempo
                val want=song.gap(i)
                val miss=abs(d-want)
                if(miss>.098+.191*want)return false
                err+=miss
                if(i==0)continue
                // Where the caller left a noticeable gap, a flat machine-gun
                // rhythm or a reversed long-short pair should not earn a star.
                val jump=want-song.gap(i-1)
                if(abs(jump)>.131 && (d-gaps[i-1]/tempo)*sign(jump)<.192*abs(jump))return false
            }
            return err/n<=.105
        }
    }
    var memory=0; private set
    val pieces get()=memory and 63
    val stars get()=memory ushr 6
    val count get()=pieces.countOneBits()
    fun has(i:Int)=pieces and (1 shl i)!=0
    fun sings(i:Int)=stars and (1 shl i)!=0
    fun restore(code:Int){
        // Ignore unknown bits and stars without matching ornaments.
        memory=if(code in 0..4095)(code and 63) or (code and ((code and 63) shl 6)) else 0
    }
    var at=-1000.0;private set
    var fresh=false;private set
    var precise=false;private set
    var upgrade=false;private set
    val age get()=game.time-at
    val awarded get()=at>0 && mail.active
    val name get()=names[mail.voice]
    val result get()=when{
        fresh&&count==6->"六件挂饰到齐！"
        fresh->mail.sender+"送你"+name
        upgrade->name+"上多了一颗星"
        precise->"这次连停顿都一样！"
        else->name+"又响了"
    }
    private var cursor=-1
    var played=-1;private set
    private val hit=DoubleArray(6){-1000.0}
    fun pulseAt(i:Int)=pulse(game.time-hit[i],.46)
    val performing get()=cursor>=0 && game.time-mail.partyAt<6.0
    private var nextBell=0
    fun resetMoment(){at=-1000.0;fresh=false;precise=false;upgrade=false;nextBell=0}
    fun quiet(){resetMoment();cursor=-1;played=-1;hit.fill(-1000.0)}
    fun receive(spacing:DoubleArray) {
        resetMoment()
        if(!mail.matched||mail.foreign||mail.replaying)return
        val which=mail.voice
        at=game.time
        precise=inStep(mail.call,spacing)
        fresh=!has(which);upgrade=precise&&!sings(which)
        memory=memory or (1 shl which)
        if(precise)memory=memory or (64 shl which)
        hit[which]=game.time
        game.sound("glass",if(mail.front)Post.home else SnowMail.emblem*Town.WORLD,.30,notes[which])
    }
    fun carillon(){
        if(count!=6||performing)return
        cursor=0;played=-1
        game.sound("strings",SnowMail.emblem*Town.WORLD,.34,.749154)
    }
    fun tick(){
        val time=game.time
        if(cursor>=0){
            val age=time-mail.partyAt
            if(age>=6.0 || mail.active||game.inConcert||mail.studio.posing){
                cursor=-1;played=-1
            }else if(cursor<carol.size && age>=beats[cursor]){
                val i=carol[cursor++]
                played=i
                hit[i]=time
                game.sound("railkey"+intArrayOf(1,5,0,4,6,3)[i],hook[i]*Town.WORLD,.61,notes[i])
                if(i==5||i==0)game.sound("glass",hook[i]*Town.WORLD,.196,notes[i])
                if(cursor==9||cursor==17)game.sound("strings",SnowMail.emblem*Town.WORLD,.268,if(cursor==9).89 else 1.0)
            }
        }
        if(!awarded||nextBell>2)return
        val point=if(mail.front)Post.home else hook[mail.voice]*Town.WORLD
        if(nextBell==0&&age>=.177){
            if(precise)game.sound("starwake",point,.322,notes[mail.voice])
            nextBell=1
        }
        if(nextBell==1&&mail.step==SnowMail.Step.SENT&&mail.age>=.369){
            game.sound("pluck",point,.227,notes[mail.voice])
            nextBell=2
        }
        if(nextBell==2&&mail.step==SnowMail.Step.SENT&&mail.age>=1.186){
            hit[mail.voice]=time
            game.sound("glass",point,.42,if(precise)1.498 else 1.0)
            nextBell=3
        }
    }
}

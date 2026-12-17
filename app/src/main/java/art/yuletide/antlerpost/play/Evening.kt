package art.yuletide.antlerpost.play

import kotlin.math.*

/** Weather is rendered in volume. The dome moves independently of the fixed
 * stars. The postal route, the mountains and the player's view never move. */
class Evening(private val post:Post,private val dome:Toy){
    private val wind=post.item("auraFog")
    private val curtains=post.item("auraCurtain")
    private val woods=List(4){post.item("lightsOverHill$it")}
    private val flurries=List(3){post.item("flakeField$it")}
    private val plumes=Hearths.stacks.mapIndexed { i,_ -> post.item("chimneySmoke$i","auraSteam") }
    private val spillage=List(8){i->post.item("candleFloor$i","auraOrb4","house$i")}
    fun pose(t:Double,beat:Double){
        val warm=post.order.size/8.0
        dome.pose(Z,spin(y=.103*sin(t*.258)+.051*sin(t*.073),z=.009*sin(t*.421)))
        wind.pose(V(.0,.017+.041*sin(t*.316),.0),spin(y=.176*sin(.171*t)))
        val intro=if(post.inConcert && post.finale!=Finale.HEARTH)
            smooth((post.songTime-5.37)/.69)*(1-smooth((post.songTime-11.37)/1.56)) else .0
        val rise=(if(post.inConcert) .07*beat else .0)+.59*intro
        // Inset the entire curtain, preserving angular size even at its highest swell.
        val inset=.836
        curtains.pose3(V(.0,.491*sin(.314*t)+.331*warm+rise,.0)*inset,
            spin(y=.12*sin(.211*t)+.079*sin(.429*t),z=.029*cos(.34*t)),V(1.0,.946+.022*sin(.607*t)+.108*warm,1.0)*inset)
        for(i in woods.indices)woods[i].shown=post.order.size>=2*(i+1)
        for(i in flurries.indices){
            val fall=(t*(.1034+i*.0369)+i*.321)%1.88
            val drift=.068*sin(.621*t+2*i)+.039*cos(t*.423+i)
            flurries[i].pose(V(drift,-fall,.057*cos(t*.477+i)),spin(y=.092*sin(t*.277+i)-t*(.008+i*.005)))
        }
        for(i in plumes.indices){
            val k=i*.913
            val b=(if(i==plumes.lastIndex).417 else .948+.16*sin(k*2.0))
            val flicker=.94+.102*sin(1.177*t+k)+.031*beat
            val gust=.094*sin(.696*t+k)+.078*sin(.941*t+2.0*k)
            plumes[i].pose3(Hearths.stacks[i],spin(.045*cos(t*.64+k),.129*sin(.474*t+k),gust),
                V(b*(.876+.263*sin(t*.497+k)),b*flicker,b))
        }
        for(i in spillage.indices){
            val on=post.lit[i]
            if(!on){spillage[i].shown=false;continue}
            val glimmer=.268*post.skyScore.level[i]
            val flicker=1.0+.058*sin(3.721*t+i)+glimmer
            spillage[i].pose3(V(Valley.offsets[i],.017,.207),spin(-1.494),
                V(15.769*flicker,11.118*flicker,1.0))
        }
    }
}

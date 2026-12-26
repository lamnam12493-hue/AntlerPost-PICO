package art.yuletide.antlerpost.play

import kotlin.math.*

/** One real ornament travels from the answering voice to a particular
 * hook. The rack stays in sled space when we lean out or change stops. */
internal class GarlandArt(private val p:Post,private val m:SnowMail) {
    private val g=m.garland
    private fun make(name:String,asset:String,parent:String="")=p.item("ledger"+name,asset,parent)
    private val pine=make("Pine","pineEaves")
    private val hem=make("Hem","mantel")
    private val sock=make("Sock","stocking")
    private val wool=make("Wool","glintAmber")
    private val halo=make("Wreath","auraOrb0")
    private val bows=listOf(0,1,3).mapIndexed{j,i->make("Bow$j",if(j==1)"baubleBow" else "berryBow","ledgerBox$i")}
    private val empty=List(6){make("Empty$it","waitingHook")}
    private val goods=List(6){make("Token$it","glintAmber")}
    private val gold=List(6){make("Gold$it","laceStar")}
    private val warm=List(6){make("Warm$it","auraOrb0")}
    private val twinkle=List(6){make("Twinkle$it","glintAmber")}
    private val petals=List(9){make("Petal$it",if(it%3==1)"snowPetal" else if(it%2==0)"glintMint" else "glintAmber")}
    private val back=spin(y=PI)
    private var snow=false
    init {
        pine.pose(V(.0,.0,.55),back)
        hem.pose(V(.0,.0,.55),back)
        bows[0].pose(V(.0,.048,-.065),back*spin(.11,.04,.18),1.23)
        bows[1].pose(V(-.017,.016,-.046),back*spin(-.11,-.17,-.12),1.31)
        bows[2].pose(V(.0,.049,-.0767),back*spin(.09,-.068,.13),1.18)
        for(petal in petals)petal.shown=false
    }
    fun paint(){
        val t=p.time
        val invited=m.sinceProp(5)
        val shake=pulse(invited,.91)*sin(10.72*invited)
        val ring=if(g.performing)pulse(t-m.partyAt,6.0) else .0
        val swing=sin(5.68*t)*ring
        val found=g.count==6
        val hint=if(!m.active&&!m.studio.posing&&!found&&invited<4.7)(0..5).first{!g.has(it)} else -1
        sock.pose(V(.31,.055,.507),back*spin(-.19,.063,.13+.044*sin(2.2*t)+.36*shake+.263*swing),1.04+.059*ring)
        val hot=if(m.active||m.studio.posing).0 else if(found)1.04+.245*sin(t*5.92) else .69*pulse((t+1.5)%5.1,1.15)
        wool.pose(V(.318,.039,.485),back*spin(z=t),.542*hot)
        halo.pose(Garland.sock,back,2.55*hot)
        val front=m.front
        val d=if(front)2.77 else 1.0
        val centre=if(front)V(.278,.28,-1.37) else V(-.112,.293,.489)
        val face=if(front)identity else back
        val sent=m.step==SnowMail.Step.SENT
        val dt=if(sent)m.age-.338 else -.5
        val settle=smooth(dt/.851)
        val travelling=g.awarded && settle<1.0
        val lift=g.age
        for(i in 0..5){
            val pin=Garland.hook[i]
            val chosen=travelling&&m.voice==i
            val playing=if(m.active&&m.voice==i&&!g.awarded)max(pulse(m.sideAge(0),.37),pulse(m.sideAge(1),.37)) else .0
            val wave=if(i==hint).85+.135*sin(t*9) else max(playing,g.pulseAt(i))
            val angle=.073*sin(t*2.1+1.43*i)+.291*wave*sin(13*t+i)+.196*ring*cos(t*5.81+i*.933)
            val pos=pin+V(-.022*sin(angle),.006*wave+.021*(1-cos(angle)),-.002-.016*wave)
            val base=back*spin(.19,.075*sin(t+i),angle)
            val glow=if(g.sings(i)).711+.218*sin(t*2.93+i) else .0
            // Keep a small rhythm medal on the desk. The actual prize waits in reach.
            val show=g.has(i)
            empty[i].pose(pos,base,1.078+.29*wave,true)
            var at=pos
            var q=base
            var size=1.181+.264*wave
            var gleam=.996*glow+wave*2.714+(if(show).482 else .0)
            if(chosen){
                // The front invitation never takes a shortcut through the
                // viewer. It dissolves there and appears behind on its hook.
                val u=if(front).0 else settle
                val f=pop((lift-.053)/.583)
                val spinIn=(1-smooth(lift/.577))
                val basePoint=centre+face*V(.0,-.018*(1-f)+.0037*sin(4*t),.021)*d
                val side=if(pin.x>centre.x)1.0 else -1.0
                at=basePoint.mix(pin,u)+V(.087*side,.061,-.115)*sin(PI*u)
                q=face*spin(.24+.061*sin(7*t),-.247*sin(3.219*t)-.947*spinIn, .163*sin(4*t)-.613*spinIn+.384*side*sin(2*PI*u))
                size=(((1.896+.069*sin(t*5))*(1-u)+1.181*u)*d*f)*(if(front)1-settle else 1.0)
                gleam=(3.05+.468*sin(t*5)+1.473*pulse(lift,.774))*size*.63
            }
            val cap=at+q*V(.0129,.0163,.0092)*size
            val star=if(chosen&&g.upgrade)pop((lift-.328)/.361) else 1.0
            goods[i].pose(at,q,size*.79,show)
            gold[i].pose(cap,q*spin(z=.123*cos(t*3.6)),.946*size*star,g.sings(i)&&show)
            warm[i].pose(at+q*V(.0,.0,-.011)*size,q,gleam,show||wave>.0)
            val glimmer=if(chosen)max(.204,pulse((lift+.033)%1.043,.749)) else max(.776*wave,if(show)pulse((t+i*1.173)%6.71,.754) else .0)
            twinkle[i].pose(cap+q*V(.0,.002,.008)*size,q*spin(z=t*2.14),.599*glimmer*size)
        }
        if(!travelling&&!snow)return
        if(!g.awarded||sent&&dt>1.631){
            for(v in petals)v.shown=false
            snow=false
            return
        }
        snow=true
        for(j in petals.indices){
            val land=dt>.723&&!front
            val a=j*2.397+.243*t
            val u=((if(land)dt-.714 else lift)-.046*j)/(if(land).478 else .831)
            val scale=if(land)1.0 else d
            val origin=if(land)Garland.hook[m.voice] else centre
            val v=origin+face*V(cos(a)*(.021+.064*u),sin(a)*(.015+.071*u)-.029*u*u,.023+.021*u)*scale
            petals[j].pose(v,face*spin(z=t*2+j),scale*(if(j%3==1).637 else .571)*pulse(u,1.0),u in .0..1.0)
        }
    }
}

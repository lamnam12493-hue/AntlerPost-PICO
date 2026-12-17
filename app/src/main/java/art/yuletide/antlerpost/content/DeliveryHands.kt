package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.*

/** Only app-space finger positions. Nothing tracked is stored outside this frame or logged. */
internal data class Fingers(val index:V,val thumb:V) {
    val gap get()=(index-thumb).length()
    val middle get()=(index+thumb)*.5
    val usable get()=index.sane() && thumb.sane() && gap in .0002.. .24
}

/** One owner per object, not per game. Either hand may own the parcel while
 * the other rings a bell. Independently released pinch gestures never release
 * the opposite hand. No sensor history is retained beyond the live gesture. */
internal class DeliveryHands(private val post:Post){
    private class Contact {
        var key=""
        var bell=-1
        var closed=false
        var delta=Z
        var start=Z
        var missed=.0
        var range=.0
        var until=-1.0
        var over=-1
        var primed=false
        var index:V?=null
        var playing=-1
        val engaged get()=key.isNotEmpty()
    }
    private val grips=Array(2){Contact()}
    private val ray=Contact()
    val direct get()=grips.any{it.engaged}
    private fun acquire(g:Contact,key:String,origin:V):Boolean{
        if(g.engaged||post.time<g.until)return false
        val bell=post.ride.key(key)
        if(bell>=0){
            if(grips.any{it.bell==bell}||ray.bell==bell)return false
            post.ride.strike(bell)
        }else if(!post.grab(key))return false
        g.key=key;g.bell=bell;g.delta=Z;g.start=origin;g.range=.0;g.missed=.0
        return true
    }
    private fun slide(g:Contact,v:V){
        if(!g.engaged||!v.sane())return
        g.delta=v
        if(g.bell>=0){
            val amount=(g.bell*2-1)*v.x+.324*maxOf(.0,v.z)
            g.range=maxOf(.0,amount)
            post.ride.tug(g.bell,amount)
        }else{
            g.range=maxOf(g.range,v.length())
            post.move(v)
        }
    }
    private fun finish(g:Contact,cancel:Boolean,allowTap:Boolean){
        if(!g.engaged)return
        if(g.bell>=0){
            post.ride.tug(g.bell,.0)
            if(!cancel&&g.range>=.042)post.ride.shift(g.bell*2-1)
        }else if(post.held.isNotEmpty()){
            val tap=allowTap&&g.range<.011
            post.letGo(cancel||tap)
            if(tap&&!cancel)post.tap(g.key)
        }
        g.until=post.time+.129
        g.key="";g.bell=-1;g.start=Z;g.delta=Z;g.range=.0;g.missed=.0
    }
    fun drag(k:String){acquire(ray,k,Z)}
    fun shift(d:V){if(d.sane())slide(ray,ray.delta+d)}
    fun drop(cancel:Boolean)=finish(ray,cancel,false)
    fun tap(k:String){
        if(ray.engaged||post.time<ray.until||grips.any{it.engaged&&it.key==k})return
        if(grips.any{post.time<it.until}&&post.ride.key(k)<0)return
        post.tap(k)
    }
    fun interrupt(){
        finish(ray,true,false)
        for(g in grips){
            finish(g,true,false)
            g.closed=false;g.over=-1;g.primed=false;g.index=null;g.playing=-1;g.until=post.time+.139
        }
    }
    fun sample(left:Fingers?,right:Fingers?,dt:Double){
        if(ray.engaged&&ray.bell<0&&post.held.isEmpty())finish(ray,true,false)
        for(i in 0..1){
            val g=grips[i];val f=if(i==0)left else right
            if(g.engaged&&g.bell<0&&post.held.isEmpty())finish(g,true,false)
            if(f==null||!f.usable){
                g.missed+=dt
                if(g.missed>.16){
                    finish(g,true,false)
                    g.closed=false;g.over=-1;g.primed=false;g.index=null;g.playing=-1
                }
                continue
            }
            val recovery=g.missed>.05
            g.missed=.0
            val prior=g.index
            g.index=null
            val was=g.closed
            g.closed=f.gap<(if(was).04 else .0228)
            if(g.engaged){
                if(!g.closed){finish(g,recovery,true);continue}
                val next=f.middle-g.start
                if((next-g.delta).length()>.229){finish(g,true,false);continue}
                slide(g,next);continue
            }
            val bell=post.ride.nearest(f.middle)
            if(g.closed&&!was&&post.time>=g.until){
                val hit=(0..7).firstOrNull { k->post.rail.slot(k)>=0&&(f.middle-post.rail.home(k)).length()<.036 }
                if(hit!=null){post.rail.pluck(hit);g.playing=hit;continue}
                if(bell>=0){acquire(g,"tug$bell",f.middle);g.over=bell;continue}
                val key=when(post.phase){
                    Phase.READY->"parcel"
                    Phase.GIFT->"reply"
                    Phase.TREE->"tree"
                    else->continue
                }
                if((f.middle-post.focus).length()<=(if(key=="tree").131 else .091))acquire(g,key,f.middle)
            }else if(!g.closed&&post.time>=g.until){
                // An open finger can also brush a clapper. Entry hysteresis
                // prevents a stationary finger from generating repeated strikes.
                if(f.gap>.042){
                    g.index=f.index
                    if(prior!=null&&!recovery)g.playing=post.rail.brush(prior,f.index,g.playing)
                }
                val side=if(f.index.x<.0)0 else 1
                val length=(f.index-post.ride.hand(side)).length()
                if(length>.095){g.over=-1;g.primed=true}
                else if(length<.052&&g.over!=side&&g.primed&&f.gap>.052){
                    post.ride.strike(side);g.over=side;g.primed=false
                }
            }
        }
    }
}

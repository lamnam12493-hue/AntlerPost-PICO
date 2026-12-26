package art.yuletide.antlerpost.content

import art.yuletide.antlerpost.play.*

/** Only app-space finger positions. Nothing tracked is stored outside this frame or logged. */
internal data class Fingers(val index:V,val thumb:V,val pose:Array<V?>?=null) {
    val gap get()=(index-thumb).length()
    val middle get()=(index+thumb)*.5
    val usable get()=index.sane() && thumb.sane() && gap in .0002.. .24
}

/** One owner per object, not per game. Either hand may own the parcel while
 * the other rings a bell. Independently released pinch gestures never release
 * the opposite hand. No sensor history is retained beyond the live gesture. */
internal class DeliveryHands(private val post:Post,private val onKey:(String)->Unit={}){
    private val gloves=Array(2){GloveRig(post,it)}
    private val travel=DoubleArray(DeckKeys.names.size)
    private val lastTouch=DoubleArray(DeckKeys.names.size){-5.0}
    fun press(key:Int)=maxOf(travel[key],pulse(post.time-lastTouch[key],.237))
    fun rayKey(name:String,physical:Boolean=false){
        val k=DeckKeys.names.indexOf(name)
        if(k>=0&&(physical||grips.none{it.button==k})&&DeckKeys.enabled(k,post)&&post.time-lastTouch[k]>(if(DeckKeys.bell(k)).13 else .48)&&post.held.isEmpty()){
            lastTouch[k]=post.time
            post.sound("lock",DeckKeys.centers[k],.39,1.07)
            onKey(name)
        }
    }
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
        var waitKey=-1
        var entered=.0
        var charm:String?=null
        var overHook=false
        var button=-1
        var mustOpen=false
        var nose=false
        var near=false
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
            val amount=(g.bell*2-1)*v.x+.69*maxOf(.0,v.z)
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
            if(!cancel&&g.range>=.034)post.ride.shift(g.bell*2-1)
        }else if(post.held.isNotEmpty()){
            val tap=allowTap&&g.range<.011
            post.letGo(cancel||tap)
            if(tap&&!cancel)post.tap(g.key,alreadyGripped=true)
        }
        g.until=post.time+.129
        g.key="";g.bell=-1;g.start=Z;g.delta=Z;g.range=.0;g.missed=.0
    }
    fun drag(k:String){if(k!="parcel"||!post.nearParcel)acquire(ray,k,Z)}
    fun shift(d:V){if(d.sane())slide(ray,ray.delta+d)}
    fun drop(cancel:Boolean)=finish(ray,cancel,false)
    fun tap(k:String){
        if(k=="parcel"&&post.nearParcel)return
        if(ray.engaged||post.time<ray.until||grips.any{it.engaged&&it.key==k})return
        if(grips.any{post.time<it.until}&&post.ride.key(k)<0)return
        post.tap(k)
    }
    fun interrupt(){
        for(i in gloves.indices){gloves[i].hide();post.keepsakes.follow(i,null)}
        post.nearParcel=false;post.handAvailable=false;travel.fill(.0)
        finish(ray,true,false)
        for(g in grips){
            finish(g,true,false)
            g.closed=false;g.over=-1;g.primed=false;g.index=null;g.playing=-1;g.button=-1;g.waitKey=-1;g.charm=null;g.nose=false;g.near=false;g.mustOpen=true;g.until=post.time+.139
        }
    }
    fun sample(left:Fingers?,right:Fingers?,dt:Double){
        travel.fill(.0)
        post.nearParcel=false
        post.handAvailable=left?.usable==true||right?.usable==true
        if(ray.engaged&&ray.bell<0&&post.held.isEmpty())finish(ray,true,false)
        for(i in 0..1){
            val g=grips[i];val f=if(i==0)left else right
            if(g.engaged&&g.bell<0&&post.held.isEmpty())finish(g,true,false)
            g.near=false
            if(f==null||!f.usable){
                post.keepsakes.follow(i,null)
                g.missed+=dt
                if(g.missed>.16){
                    if(g.engaged&&g.bell<0)post.lostAt=post.time
                    if(g.engaged||g.closed)g.mustOpen=true
                    finish(g,true,false)
                    g.button=-1;g.waitKey=-1;g.charm=null;g.nose=false
                    g.closed=false;g.over=-1;g.primed=false;g.index=null;g.playing=-1
                }
                continue
            }
            val recovery=g.missed>.05
            g.missed=.0
            val prior=g.index
            g.index=null
            val was=g.closed
            if(g.mustOpen){
                if(f.gap<.043)continue
                g.mustOpen=false
            }
            g.closed=f.gap<(if(was).043 else .026)
            if(g.engaged){
                if(!g.closed){finish(g,recovery,true);continue}
                val next=f.middle-g.start
                if((next-g.delta).length()>.229){finish(g,true,false);continue}
                slide(g,next);continue
            }
            // Distinct raised keys require an actual approach. No empty portion
            // of the caption or invisible plane consumes a hand or a ray.
            val keyAt=DeckKeys.closest(f.index,post=post)
            val fingertip=if(g.closed)f.middle else f.index
            post.keepsakes.follow(i,fingertip)
            val charm=post.keepsakes.hit(fingertip)
            val onHook=charm?.startsWith("fingerHook")==true
            if(charm!=g.charm||charm!=null&&g.closed&&!was||onHook&&g.overHook){
                if(charm!=g.charm)g.overHook=onHook&&(prior!=null||g.closed&&!was||g.until>post.time)
                g.charm=charm
                if(charm!=null&&!recovery&&(prior!=null||g.closed&&!was||g.overHook)&&post.keepsakes.touch(charm,i)){
                    post.keepsakes.follow(i,fingertip)
                    g.index=null;g.until=post.time+.20
                    continue
                }
            }
            if(DeckKeys.closest(f.index,.009,post)<0)g.button=-1
            if(keyAt!=g.waitKey){g.waitKey=keyAt;g.entered=post.time}
            if(!g.closed&&keyAt>=0&&DeckKeys.enabled(keyAt,post)&&post.held.isEmpty()){
                travel[keyAt]=.36
                if(g.button<0&&!recovery&&post.time-g.entered>=(if(DeckKeys.bell(keyAt)).0 else .092)){
                    g.button=keyAt;g.index=null;rayKey(DeckKeys.names[keyAt],true)
                }
                continue
            }
            if(post.time<g.until)continue
            val distance=(f.middle-post.focus).length()
            val ready=(post.phase==Phase.READY||post.phase==Phase.GIFT)&&!post.mail.active&&post.held.isEmpty()
            g.near=ready&&minOf(distance,(f.index-post.focus).length())<.098
            if(g.near)post.nearParcel=true
            if((f.index-post.nosePosition).length()>.065)g.nose=false
            if(!g.nose&&!g.closed&&prior!=null&&!recovery&&post.held.isEmpty()&&
               (f.index-post.nosePosition).length()<.034&&(prior-post.nosePosition).length()>=.034){
                g.nose=true;post.tap("nose")
            }
            val bell=post.ride.nearest(f.middle)
            if(g.closed&&!was&&post.time>=g.until){
                val button=DeckKeys.closest(f.middle,post=post)
                if(button>=0&&DeckKeys.enabled(button,post)){g.button=button;rayKey(DeckKeys.names[button],true);continue}
                val side=if(f.middle.x<0)0 else 1
                if((f.middle-post.ride.arrow(side)).length()<.031){post.tap("sled$side");continue}
                val hit=(0..7).firstOrNull { k->post.rail.canPlay(k)&&(f.middle-post.rail.home(k)).length()<.030 }
                if(hit!=null){post.rail.pluck(hit);g.playing=hit;continue}
                if(bell>=0){acquire(g,"tug$bell",f.middle);g.over=bell;continue}
                val key=when(post.phase){
                    Phase.READY->"parcel"
                    Phase.GIFT->"reply"
                    Phase.TREE->"tree"
                    else->continue
                }
                if(distance<=(if(key=="tree").131 else .098))acquire(g,key,f.middle)
                else if(ready&&distance<.176)post.blockedAt=post.time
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
                else if(length<.045&&g.over!=side&&g.primed&&f.gap>.052){
                    post.ride.strike(side);g.over=side;g.primed=false
                }
            }
        }
        for(i in 0..1){
            gloves[i].paint(if(i==0)left else right,grips[i].near,grips[i].engaged,post.time)
        }
    }
}

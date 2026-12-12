package com.mossio.fartking

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MainActivity : Activity() {
    private lateinit var game: FartGame
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 12, 39)
        window.navigationBarColor = Color.rgb(20, 12, 39)
        game = FartGame(this)
        setContentView(game)
    }
    override fun onPause() { game.save(); super.onPause() }
    override fun onDestroy() { game.close(); super.onDestroy() }
}

private class FartGame(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences("mossio_fart_king", Context.MODE_PRIVATE)
    private var started = prefs.getBoolean("started", false)
    private var level = prefs.getInt("level", 1).coerceIn(1, 100)
    private var xp = prefs.getInt("xp", 0)
    private var coins = prefs.getLong("coins", 0L)
    private var taps = prefs.getLong("taps", 0L)
    private var power = prefs.getInt("power", 1)
    private var turbo = prefs.getInt("turbo", 1)
    private var best = prefs.getInt("best", level)
    private var muted = prefs.getBoolean("muted", false)
    private var toast = ""
    private var toastTicks = 0
    private var burst = 0
    private var tone: ToneGenerator? = if (muted) null else ToneGenerator(AudioManager.STREAM_MUSIC, 35)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE) {
        p.color = color; p.textSize = size; p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD); c.drawText(s, x, y, p)
    }
    private fun box(c: Canvas, l: Float, t: Float, r: Float, b: Float, color: Int, rad: Float = 20f) {
        p.color = color; c.drawRoundRect(l, t, r, b, rad, rad, p)
    }
    private fun btn(c: Canvas, title: String, detail: String, l: Float, t: Float, r: Float, b: Float, color: Int) {
        box(c,l,t+4,r,b+4,Color.argb(90,0,0,0))
        box(c,l,t,r,b,color)
        txt(c,title,(l+r)/2,t+(b-t)*.43f,16f)
        p.typeface = Typeface.DEFAULT; p.textSize = 10f; p.color = Color.WHITE
        c.drawText(detail,(l+r)/2,t+(b-t)*.76f,p)
    }
    override fun onDraw(c: Canvas) {
        val w=width.toFloat(); val h=height.toFloat()
        p.shader=LinearGradient(0f,0f,w,h,intArrayOf(Color.rgb(25,13,49),Color.rgb(68,30,94),Color.rgb(15,55,67)),null,Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,p); p.shader=null
        for(i in 0..9){p.color=Color.argb(22,255,255,255);c.drawCircle(((i*97+31)%w.toInt().coerceAtLeast(1)).toFloat(),((i*149+60)%h.toInt().coerceAtLeast(1)).toFloat(),8f+(i%3)*5,p)}
        if(!started){
            txt(c,"MOSSIO",w/2,h*.17f,24f,Color.rgb(130,245,255))
            txt(c,"FART KING",w/2,h*.26f,min(w*.105f,44f),Color.rgb(255,244,218))
            txt(c,"THE THRONE OF TOOT",w/2,h*.31f,12f,Color.rgb(255,198,92))
            mascot(c,w/2,h*.49f,min(w*.23f,94f))
            txt(c,"Tap your way to legendary levels.",w/2,h*.66f,14f,Color.rgb(255,240,220))
            btn(c,"LET'S TOOT!","START YOUR LEGEND",w*.15f,h*.73f,w*.85f,h*.84f,Color.rgb(232,91,105))
            txt(c,"A silly game by MOSSIO  •  v1.0",w/2,h*.93f,11f,Color.LTGRAY)
            return
        }
        txt(c,"MOSSIO FART KING",w/2,h*.075f,min(w*.058f,23f),Color.rgb(255,244,218))
        txt(c,"LEVEL $level / 100",w/2,h*.14f,23f,Color.rgb(255,211,91))
        txt(c,"POWER x$power     COINS $coins",w/2,h*.19f,14f)
        val l=w*.12f; val r=w*.88f; val top=h*.225f
        box(c,l,top,r,top+16f,Color.argb(100,255,255,255),9f)
        val progress=if(level>=100)1f else (xp.toFloat()/(level*20)).coerceIn(0f,1f)
        box(c,l,top,l+(r-l)*progress,top+16f,Color.rgb(112,245,149),9f)
        txt(c,if(level>=100)"MAXIMUM TOOT POWER!" else "$xp / ${level*20} XP",w/2,top+38f,12f,Color.rgb(255,240,220))
        mascot(c,w/2,h*.43f,min(w*.23f,94f))
        txt(c,when{level>=100->"THE LEGENDARY CLOUD!";level>=75->"UNSTOPPABLE!";level>=40->"THAT'S LOUD!";else->"TOOT TO THE TOP!"},w/2,h*.565f,15f,Color.rgb(255,205,113))
        val rad=min(w*.22f,90f); val cy=h*.685f
        p.shader=RadialGradient(w/2-rad*.2f,cy-rad*.2f,rad*1.5f,intArrayOf(Color.rgb(255,190,89),Color.rgb(240,83,100),Color.rgb(144,48,150)),null,Shader.TileMode.CLAMP)
        c.drawCircle(w/2,cy,rad,p);p.shader=null
        p.style=Paint.Style.STROKE;p.strokeWidth=5f;p.color=Color.rgb(255,239,177);c.drawCircle(w/2,cy,rad,p);p.style=Paint.Style.FILL
        txt(c,"💨",w/2,cy+17f,48f);txt(c,"TAP TO TOOT!",w/2,cy+rad+27f,13f,Color.rgb(255,240,220))
        val gap=w*.035f; val y=h*.825f; val b=h*.925f
        btn(c,"POWER UP","Lv.$power • ${power*25} coins",w*.07f,y,w/2-gap/2,b,Color.rgb(47,145,117))
        btn(c,"TURBO","Lv.$turbo • ${turbo*40} coins",w/2+gap/2,y,w*.93f,b,Color.rgb(91,94,190))
        txt(c,"TAPS: $taps     BEST LEVEL: $best",w/2,h*.965f,10f,Color.LTGRAY)
        txt(c,if(muted)"🔇" else "🔊",w*.91f,h*.075f,21f)
        if(toastTicks>0){box(c,w*.14f,h*.32f,w*.86f,h*.385f,Color.argb(230,25,17,42));txt(c,toast,w/2,h*.36f,14f,Color.rgb(255,240,220));toastTicks--}
        if(burst>0){for(i in 0..6){p.color=Color.argb((burst*12).coerceIn(0,170),150,245,160);c.drawCircle(w/2+(i-3)*25f,h*.43f+((i%2)*2-1)*burst*2f,5f,p)};burst--}
        postInvalidateDelayed(80)
    }
    private fun mascot(c:Canvas,cx:Float,cy:Float,s:Float){
        p.color=Color.argb(90,117,255,177);c.drawCircle(cx-s*.58f,cy+s*.42f,s*.32f,p);c.drawCircle(cx+s*.58f,cy+s*.42f,s*.32f,p)
        p.color=Color.rgb(82,211,116);c.drawCircle(cx,cy,s,p)
        p.color=Color.rgb(49,151,92);p.style=Paint.Style.STROKE;p.strokeWidth=4f;c.drawCircle(cx,cy,s,p);p.style=Paint.Style.FILL
        p.color=Color.WHITE;c.drawCircle(cx-s*.34f,cy-s*.12f,s*.19f,p);c.drawCircle(cx+s*.34f,cy-s*.12f,s*.19f,p)
        p.color=Color.rgb(28,17,48);c.drawCircle(cx-s*.30f,cy-s*.10f,s*.075f,p);c.drawCircle(cx+s*.30f,cy-s*.10f,s*.075f,p)
        p.color=Color.rgb(75,39,65);p.style=Paint.Style.STROKE;p.strokeWidth=4f;c.drawArc(cx-s*.25f,cy+s*.12f,cx+s*.25f,cy+s*.52f,15f,150f,false,p);p.style=Paint.Style.FILL
        val crown=Path().apply{moveTo(cx-s*.48f,cy-s*.78f);lineTo(cx-s*.42f,cy-s*1.23f);lineTo(cx-s*.12f,cy-s*.91f);lineTo(cx,cy-s*1.34f);lineTo(cx+s*.14f,cy-s*.91f);lineTo(cx+s*.43f,cy-s*1.2f);lineTo(cx+s*.48f,cy-s*.78f);close()}
        p.color=Color.rgb(255,197,54);c.drawPath(crown,p)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.action!=MotionEvent.ACTION_UP)return true
        val x=e.x;val y=e.y;val w=width.toFloat();val h=height.toFloat()
        if(!started){if(y>h*.68f){started=true;message("WELCOME TO THE THRONE!")};invalidate();return true}
        if(x>w*.80f&&y<h*.13f){muted=!muted;if(muted){tone?.release();tone=null}else tone=ToneGenerator(AudioManager.STREAM_MUSIC,35);save();invalidate();return true}
        if(y in h*.60f..h*.79f){
            taps++;coins+=power.toLong();xp+=power+turbo;burst=12
            if(!muted)tone?.startTone(ToneGenerator.TONE_PROP_ACK,55)
            while(level<100&&xp>=level*20){xp-=level*20;level++;best=maxOf(best,level);message("LEVEL UP! LEVEL $level")}
            if(level>=100){xp=0;message("YOU ARE THE FART KING!")}
        }else if(y>h*.80f&&y<h*.95f){
            if(x<w*.5f){val cost=power*25L;if(coins>=cost){coins-=cost;power++;message("POWER UPGRADED!")}else message("NEED MORE COINS!")}
            else{val cost=turbo*40L;if(coins>=cost){coins-=cost;turbo++;message("TURBO UPGRADED!")}else message("NEED MORE COINS!")}
        }
        save();invalidate();return true
    }
    private fun message(s:String){toast=s;toastTicks=25}
    fun save(){prefs.edit().putBoolean("started",started).putInt("level",level).putInt("xp",xp).putLong("coins",coins).putLong("taps",taps).putInt("power",power).putInt("turbo",turbo).putInt("best",best).putBoolean("muted",muted).apply()}
    fun close(){tone?.release();tone=null}
}

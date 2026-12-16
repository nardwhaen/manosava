/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.WitchActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * [Manosaba] 아리사의 마녀 수치 (처음부터 있음). 매 턴 +1, 100이 되면 발화 마법 버튼이 켜짐.
 * (노아의 마녀 수치와 같은 방식)
 */
public class ArisaPower extends Buff implements ActionIndicator.Action {

	{
		type = buffType.POSITIVE;
		revivePersists = true;
	}

	public static final float MAX = 100f;
	public static final float GAIN = 1f;

	private float points = 0;

	public boolean isFull(){
		return points >= MAX;
	}

	public void gain( float amount ){
		if (target.buff(ArisaIgnite.class) != null) return; //발화 마법 중에는 오르지 않음
		boolean wasFull = isFull();
		points = Math.min(MAX, points + amount);
		if (!wasFull) refreshAction();
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act() {
		gain(GAIN);
		if (isFull() && target.buff(ArisaIgnite.class) == null){
			WitchActionIndicator.setAction(this); //불러온 게임에서도 버튼이 보이도록
		}
		spend(TICK);
		return true;
	}

	public void refreshAction(){
		if (isFull() && target.buff(ArisaIgnite.class) == null){
			WitchActionIndicator.setAction(this);
		} else {
			WitchActionIndicator.clearAction(this);
		}
	}

	@Override
	public void detach() {
		super.detach();
		WitchActionIndicator.clearAction(this);
	}

	public void activate(){
		if (!isFull()){
			GLog.w(Messages.get(this, "not_enough"));
			return;
		}
		points = 0;
		ArisaIgnite form = Buff.affect(target, ArisaIgnite.class);
		form.set(form.enhanced() ? ArisaIgnite.TURNS_ENHANCED : ArisaIgnite.TURNS);
		Buff.detach(target, Burning.class);
		//발동 연출: 몸에서 불꽃이 확 솟고 화면이 붉게 번쩍임
		if (target.sprite != null){
			target.sprite.emitter().burst(FlameParticle.FACTORY, 14);
			target.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "activated"));
		}
		GameScene.flash(0x661010, false);
		Sample.INSTANCE.play(Assets.Sounds.BURNING);
		WitchActionIndicator.clearAction(this);
		BuffIndicator.refreshHero();
	}

	@Override
	public String actionName() {
		return Messages.get(this, "action_name");
	}

	@Override
	public int actionIcon() {
		return HeroIcon.ARISA_WITCH;
	}

	@Override
	public Visual secondaryVisual() {
		BitmapText txt = new BitmapText(PixelScene.pixelFont);
		txt.text((int)points + "%");
		txt.hardlight(CharSprite.NEGATIVE);
		txt.measure();
		return txt;
	}

	@Override
	public int indicatorColor() {
		return 0x661010;
	}

	@Override
	public void doAction() {
		activate();
	}

	@Override
	public int icon() {
		return target.buff(ArisaIgnite.class) == null ? BuffIndicator.WITCH_METER : BuffIndicator.NONE;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, 1f - points / MAX);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)points);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)points);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("points", points);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		points = bundle.getFloat("points");
	}
}

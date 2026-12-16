/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * [Manosaba] 아리사의 발화 마법 (약한 마녀화, 처음부터 있음)
 * 기본: 20턴, 받는 피해 10% 감소, 주는 피해 10% 증가, 발화 면역.
 * 마녀화: 발화 마법(보조 직업): 30턴, 받는 피해 20% 감소, 주는 피해 20% 증가, 매 턴 주위 5x5 발화, 화염구 버튼.
 */
public class ArisaIgnite extends Buff implements ActionIndicator.Action {

	{
		type = buffType.POSITIVE;
		announced = true;
		immunities.add(Burning.class);
		immunities.add(Fire.class);
	}

	public static final float TURNS = 20f;
	public static final float TURNS_ENHANCED = 30f;
	public static final int FIREBALL_COST = 5;

	private float left = 0;

	public void set( float turns ){
		left = Math.max(left, turns);
	}

	public float left(){
		return left;
	}

	//야식 특성 등: 남은 턴 늘리기 (최대치보다 길어질 수 있음)
	public void extend( float turns ){
		left += turns;
		BuffIndicator.refreshHero();
	}

	public boolean enhanced(){
		return target instanceof Hero && ((Hero) target).subClass == HeroSubClass.ARISA_WITCH;
	}

	//화염구 한 번에 드는 남은 턴: 5, 특성으로 4/3/2
	public int fireballCost(){
		if (!(target instanceof Hero)) return FIREBALL_COST;
		return FIREBALL_COST - ((Hero) target).pointsInTalent(Talent.ARISA_FIREBALL_COST);
	}

	public boolean spendForFireball(){
		int cost = fireballCost();
		if (left < cost){
			GLog.w(Messages.get(this, "fireball_not_enough", cost));
			return false;
		}
		left -= cost;
		BuffIndicator.refreshHero();
		if (left <= 0){
			detach();
		}
		return true;
	}

	@Override
	public boolean attachTo( Char target ) {
		if (super.attachTo(target)){
			refreshAction();
			return true;
		}
		return false;
	}

	@Override
	public boolean act() {
		if (enhanced()){
			//매 턴 주위 5x5에 아리사 불 (아이템·아군은 안 탐)
			int w = Dungeon.level.width();
			int px = target.pos % w, py = target.pos / w;
			for (int y = py - 2; y <= py + 2; y++){
				for (int x = px - 2; x <= px + 2; x++){
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
					int cell = x + y*w;
					if (cell == target.pos) continue;
					ArisaFire.seed(cell, 2);
				}
			}
			refreshAction();
		}

		//불길 속의 아리사: 불(또는 불타는 지대) 위에 있으면 매 턴 체력 1/2 회복
		if (target instanceof Hero && ((Hero) target).hasTalent(Talent.ARISA_FIRE_BODY) && target.HP < target.HT){
			int pos = target.pos;
			boolean onFire = Fire.volumeAt(pos, Fire.class) > 0 || Fire.volumeAt(pos, ArisaFire.class) > 0
					|| ArisaSinZone.onZone(pos);
			if (onFire){
				int heal = Math.min(((Hero) target).pointsInTalent(Talent.ARISA_FIRE_BODY), target.HT - target.HP);
				target.HP += heal;
				target.sprite.showStatusWithIcon(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
						Integer.toString(heal), com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.HEALING);
			}
		}

		left -= TICK;
		if (left <= 0){
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	public void refreshAction(){
		if (enhanced() && ActionIndicator.action != this){
			ActionIndicator.setAction(this);
		}
	}

	@Override
	public void detach() {
		super.detach();
		ActionIndicator.clearAction(this);
		if (target != null && target.buff(ArisaPower.class) != null){
			target.buff(ArisaPower.class).refreshAction();
		}
	}

	// ===== 화염구 버튼 (마녀화 중에만) =====

	@Override
	public String actionName() {
		return Messages.get(this, "fireball_name");
	}

	@Override
	public int actionIcon() {
		return HeroIcon.ARISA_FIREBALL;
	}

	@Override
	public int indicatorColor() {
		return 0xAA2233;
	}

	@Override
	public void doAction() {
		ArisaFireball.select((Hero) target, this);
	}

	// ===== 버프 표시 =====

	@Override
	public int icon() {
		return BuffIndicator.ARISA_IGNITE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.resetColor();
	}

	@Override
	public float iconFadePercent() {
		float max = enhanced() ? TURNS_ENHANCED : TURNS;
		return Math.max(0, (max - left) / max);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)Math.ceil(left));
	}

	@Override
	public String name() {
		return Messages.get(this, enhanced() ? "name_enhanced" : "name");
	}

	@Override
	public String desc() {
		if (enhanced()){
			return Messages.get(this, "desc_enhanced", fireballCost(), dispTurns(left));
		}
		return Messages.get(this, "desc", dispTurns(left));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("left", left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat("left");
	}
}

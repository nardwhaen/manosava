/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */


package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.noa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.noa.Noa;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;

/**
 * 물거품이 되어: 물 위에서만 사용. 켜져 있는 동안 물 위에 있으면 해로운 상태이상 면역,
 * 켤 때 걸려 있던 해로운 상태이상 해제. 켤 때 20, 유지 매 턴 4.
 * 물을 벗어나거나, 다시 쓰거나, 충전이 모자라면 꺼짐. 사용 중 일반 공격·마법 막대·투척 무기 불가.
 */
public class BubbleForm extends ArmorAbility {

	{
		baseChargeUse = 20f;
	}

	public static final float UPKEEP = 4f;

	@Override
	public float chargeUse( Hero hero ) {
		if (hero.buff(BubbleBuff.class) != null) return 0; //끄기는 충전 없이
		return super.chargeUse(hero);
	}

	@Override
	protected void activate( ClassArmor armor, Hero hero, Integer target ) {
		BubbleBuff active = hero.buff(BubbleBuff.class);
		if (active != null){
			active.detach();
			hero.sprite.operate(hero.pos);
			hero.spendAndNext(1f);
			return;
		}
		if (!Noa.onWater(hero)){
			GLog.w(Messages.get(this, "need_water"));
			return;
		}
		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		PotionOfCleansing.cleanse(hero, 0f);
		Buff.affect(hero, BubbleBuff.class);
		hero.sprite.emitter().burst(Speck.factory(Speck.BUBBLE), 12);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(1f);
	}

	@Override
	public int icon() {
		return HeroIcon.NOA_BUBBLE; //[Manosaba] 물거품 전용 아이콘
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.UNCATCHABLE_DROP, Talent.NOA_CAN_FIGHT, Talent.WATER_PROTECTS, Talent.HEROIC_ENERGY};
	}

	//물 위에서 물거품 상태인지 (해로운 상태이상 면역 판정용)
	public static boolean blocksDebuffs( Char ch ){
		return ch.buff(BubbleBuff.class) != null && Noa.onWater(ch);
	}

	public static class BubbleBuff extends Buff {

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act() {
			Hero hero = (Hero) target;
			ClassArmor armor = hero.belongings.armor() instanceof ClassArmor ? (ClassArmor) hero.belongings.armor() : null;
			if (!Noa.onWater(hero) || armor == null || armor.charge < UPKEEP){
				detach();
				return true;
			}
			armor.charge -= UPKEEP;
			armor.updateQuickslot();

			//물이 노아를 지켜줘~: +1 신속, +2 축복, +3 투명, +4 매 턴 체력 1 (매 턴 1턴짜리로 다시 걸어서 꺼지면 바로 사라짐)
			int lvl = hero.pointsInTalent(Talent.WATER_PROTECTS);
			if (lvl >= 1) Buff.prolong(hero, Haste.class, 1.01f);
			if (lvl >= 2) Buff.prolong(hero, Bless.class, 1.01f);
			if (lvl >= 3) Buff.prolong(hero, Invisibility.class, 1.01f);
			if (lvl >= 4 && hero.HP < hero.HT){
				hero.HP++;
				hero.sprite.showStatus(CharSprite.POSITIVE, "1");
			}

			spend(TICK);
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			//1턴짜리 버프 정리
			if (target.buff(Haste.class) != null && target.buff(Haste.class).cooldown() <= 1.01f) target.buff(Haste.class).detach();
			if (target.buff(Bless.class) != null && target.buff(Bless.class).cooldown() <= 1.01f) target.buff(Bless.class).detach();
			if (target.buff(Invisibility.class) != null && target.buff(Invisibility.class).cooldown() <= 1.01f) target.buff(Invisibility.class).detach();
			if (target instanceof Hero && Dungeon.hero == target) GLog.i(Messages.get(BubbleForm.class, "ended"));
		}

		//[Manosaba] 물거품 상태인 동안 노아 몸 자체가 물거품처럼 보이게:
		// 1) 몸을 물빛으로 물들이고 조금 투명하게 (매 프레임 다시 칠해서 피격 깜빡임 뒤에도 유지)
		// 2) 몸 안쪽에서 작은 기포가 계속 보글보글 생겼다 사라짐
		// 3) 큰 거품도 가끔 몸에서 떠오름
		private transient com.watabou.noosa.particles.Emitter fizz;
		private transient com.watabou.noosa.particles.Emitter bubbles;
		private transient BubbleBody body;

		@Override
		public void fx( boolean on ) {
			if (on){
				if (target.sprite == null || target.sprite.parent == null) return;
				if (body == null || body.parent == null){
					body = new BubbleBody(target);
					target.sprite.parent.add(body);
				}
				if (fizz == null || !fizz.alive || fizz.parent == null){
					fizz = target.sprite.emitter();
					if (fizz != null) fizz.pour(FIZZ, 0.03f);
				}
				if (bubbles == null || !bubbles.alive || bubbles.parent == null){
					bubbles = target.sprite.emitter();
					if (bubbles != null) bubbles.pour(Speck.factory(Speck.BUBBLE), 0.35f);
				}
			} else {
				if (fizz != null){ fizz.on = false; fizz = null; }
				if (bubbles != null){ bubbles.on = false; bubbles = null; }
				if (body != null){ body.stop(); body = null; }
			}
		}

		//몸을 물빛으로 칠하는 보이지 않는 도우미
		private static class BubbleBody extends com.watabou.noosa.Gizmo {
			private final Char ch;
			private float time = 0;
			BubbleBody( Char ch ){ this.ch = ch; }
			@Override
			public void update() {
				super.update();
				if (ch.sprite == null) return;
				time += com.watabou.noosa.Game.elapsed;
				//물결처럼 살짝 일렁이는 물빛
				float wave = 0.5f + 0.08f * (float)Math.sin(time * 6f);
				ch.sprite.tint(0.45f, 0.85f, 1f, wave);
				if (ch.sprite.alpha() > 0.8f) ch.sprite.alpha(0.8f);
			}
			void stop(){
				if (ch.sprite != null){
					ch.sprite.resetColor();
					if (ch.invisible <= 0) ch.sprite.alpha(1f);
				}
				killAndErase();
			}
		}

		//몸 안쪽에서 생겼다가 금방 사라지는 작은 기포
		private static final com.watabou.noosa.particles.Emitter.Factory FIZZ = new com.watabou.noosa.particles.Emitter.Factory() {
			@Override
			public void emit( com.watabou.noosa.particles.Emitter emitter, int index, float x, float y ) {
				com.watabou.noosa.particles.PixelParticle p = (com.watabou.noosa.particles.PixelParticle) emitter.recycle(com.watabou.noosa.particles.PixelParticle.Shrinking.class);
				p.reset(x, y, com.watabou.utils.Random.oneOf(0xFFFFFF, 0xC8F0FF, 0x9FDCFF), com.watabou.utils.Random.Float(1f, 2f), com.watabou.utils.Random.Float(0.3f, 0.7f));
				p.speed.set(com.watabou.utils.Random.Float(-2f, 2f), -com.watabou.utils.Random.Float(4f, 10f));
			}
		};

		@Override
		public int icon() {
			return BuffIndicator.IMMUNITY;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.4f, 0.8f, 1f);
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc");
		}
	}
}

/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ZippoLighter;

//[Manosaba] 시토 아리사 공용 도우미
public class Arisa {

	public static boolean isArisa( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ARISA;
	}

	//매 턴 Hero.act에서 호출: 마녀 수치(발화 마법) 버프 유지
	public static void ensureBuffs( Hero hero ){
		if (!isArisa(hero)) return;
		if (hero.buff(ArisaPower.class) == null){
			Buff.affect(hero, ArisaPower.class);
		}
	}

	//아리사가 받는 피해 배율 (발화 마법 10%, 마녀화 20% 감소)
	public static float incomingDamageFactor( Hero hero ){
		ArisaIgnite form = hero.buff(ArisaIgnite.class);
		if (form == null) return 1f;
		return form.enhanced() ? 0.8f : 0.9f;
	}

	//아리사 쪽 공격인지 (아리사 본인, 지포 라이터, 화염구)
	private static boolean fromArisa( Object src ){
		return src == Dungeon.hero || src instanceof ZippoLighter || src instanceof ArisaFireball;
	}

	//불 피해인지 (지포 라이터, 화염구, 화상)
	private static boolean isFire( Object src ){
		return src instanceof ZippoLighter || src instanceof ArisaFireball || src instanceof Burning;
	}

	//Char.damage 맨 앞에서 호출: 아리사가 주는 피해 증가
	public static int outgoingDamage( Char target, int dmg, Object src ){
		Hero hero = Dungeon.hero;
		if (dmg <= 0 || !isArisa(hero) || target == hero || target.alignment == Char.Alignment.ALLY) return dmg;
		ArisaIgnite form = hero.buff(ArisaIgnite.class);
		if (form == null) return dmg;
		float f = 1f;
		if (fromArisa(src)) f *= form.enhanced() ? 1.2f : 1.1f;
		//마녀화 중 적이 받는 화염 피해 50/100/200% 증가 (특성)
		if (form.enhanced() && isFire(src) && hero.hasTalent(Talent.ARISA_FIRE_AMP)){
			int p = hero.pointsInTalent(Talent.ARISA_FIRE_AMP);
			f *= p == 1 ? 1.5f : (p == 2 ? 2f : 3f);
		}
		return Math.round(dmg * f);
	}
}

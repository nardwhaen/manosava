/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

/**
 * [Manosaba] 불타는 죄 (아리사 보조 직업 2): 지포 라이터를 쓴 자리에 남는 꺼지지 않는 불타는 지대.
 * - 기본 5턴 (특성으로 8/12/15턴). 값 = 남은 턴
 * - 위에 있는 적: 매 턴 피해 + 화상
 * - 위에 있는 아리사: 매 턴 보호막 +5 (최대 체력의 절반까지), 특성으로 신속·아드레날린·회복
 * - 아이템은 태우지 않음
 */
public class ArisaSinZone extends Blob {

	public static int duration( Hero hero ){
		switch (hero.pointsInTalent(Talent.ARISA_ZONE_TIME)){
			case 0: default: return 5;
			case 1: return 8;
			case 2: return 12;
			case 3: return 15;
		}
	}

	public static boolean active( Hero hero ){
		return hero != null && hero.subClass == HeroSubClass.ARISA_SIN;
	}

	//한 칸에 불타는 지대를 깔거나 남은 턴을 새로 채움
	public static void place( int cell, Hero hero ){
		if (cell < 0 || cell >= Dungeon.level.length() || Dungeon.level.solid[cell]) return;
		ArisaSinZone z = (ArisaSinZone) Dungeon.level.blobs.get(ArisaSinZone.class);
		int dur = duration(hero);
		int have = (z == null || z.cur == null) ? 0 : z.cur[cell];
		if (have >= dur) return;
		GameScene.add( Blob.seed( cell, dur - have, ArisaSinZone.class ) );
	}

	public static boolean onZone( int cell ){
		ArisaSinZone z = (ArisaSinZone) Dungeon.level.blobs.get(ArisaSinZone.class);
		return z != null && z.volume > 0 && z.cur != null && cell >= 0 && cell < z.cur.length && z.cur[cell] > 0;
	}

	@Override
	protected void evolve() {
		Hero hero = Dungeon.hero;
		int cell;
		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j*Dungeon.level.width();
				if (cur[cell] <= 0){
					off[cell] = 0;
					continue;
				}
				affect(cell, hero);
				off[cell] = cur[cell] - 1;
				volume += off[cell];
			}
		}
	}

	private void affect( int cell, Hero hero ){
		Char ch = Actor.findChar(cell);
		if (ch == null || !ch.isAlive()) return;
		if (ch == hero){
			//보호막 매 턴 +5 (최대 체력의 절반까지)
			Barrier b = Buff.affect(hero, Barrier.class);
			int cap = hero.HT / 2;
			int gain = Math.min(5, cap - b.shielding());
			if (gain > 0){
				b.incShield(gain);
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(gain), FloatingText.SHIELDING);
			}
			//[Manosaba] 불 속의 질주: 1포인트 신속, 2포인트 +아드레날린, 3포인트 +매 턴 체력 1 회복
			int p = hero.pointsInTalent(Talent.ARISA_ZONE_BUFF);
			if (p >= 1) Buff.prolong(hero, Haste.class, 1f);
			if (p >= 2) Buff.prolong(hero, Adrenaline.class, 1f);
			if (p >= 3 && hero.HP < hero.HT){
				hero.HP += 1;
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, "1", FloatingText.HEALING);
			}
		} else if (ArisaFire.canBurn(ch)){
			ch.damage(Random.NormalIntRange(1, 3 + (hero != null ? hero.lvl / 4 : 0)), this);
			if (ch.isAlive()) Buff.affect(ch, Burning.class).reignite(ch);
		}
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( FlameParticle.FACTORY, 0.08f );
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}

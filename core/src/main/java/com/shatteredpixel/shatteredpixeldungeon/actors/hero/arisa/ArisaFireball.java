/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.HashSet;

/**
 * [Manosaba] 아리사 화염구 (마녀화: 발화 마법 중 버튼)
 * - 맞은 적이 불타고 있지 않으면: 그 적 주변 3x3을 발화시키고 끝
 * - 불타고 있으면: 피해를 주고, 주변 7x7 안의 다른 적에게 튕김 (튕긴 뒤에도 같은 규칙)
 * - 튕기는 횟수 2번 (특성으로 3/4/5), 마녀화 남은 턴 5 소모 (특성으로 4/3/2)
 * - 화염구로 적이 죽으면 아리사 체력 회복
 */
public class ArisaFireball {

	//피해 출처 표시용 (Arisa.outgoingDamage에서 불 피해로 셈)
	private static final ArisaFireball SOURCE = new ArisaFireball();

	public static int bounces( Hero hero ){
		return 2 + hero.pointsInTalent(Talent.ARISA_FIREBALL_BOUNCE);
	}

	public static int damageRoll( Hero hero ){
		return Random.NormalIntRange(3 + hero.lvl/2, 6 + hero.lvl);
	}

	//처치 시 회복: 최대 체력의 10%
	public static int healOnKill( Hero hero ){
		return Math.max(1, Math.round(hero.HT * 0.1f));
	}

	public static void select( final Hero hero, final ArisaIgnite form ){
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell == null) return;
				Char target = Actor.findChar(cell);
				if (target == null || target == hero || target.alignment == Char.Alignment.ALLY
						|| !Dungeon.level.heroFOV[cell]){
					GLog.w(Messages.get(ArisaIgnite.class, "fireball_bad_target"));
					return;
				}
				if (!form.spendForFireball()) return;
				hero.busy();
				hero.sprite.zap(cell);
				Sample.INSTANCE.play(Assets.Sounds.ZAP);
				fly(hero, hero.pos, target, bounces(hero), new HashSet<Char>());
			}
			@Override
			public String prompt() {
				return Messages.get(ArisaIgnite.class, "fireball_prompt");
			}
		});
	}

	private static void fly( final Hero hero, int from, final Char target, final int bouncesLeft, final HashSet<Char> hit ){
		MagicMissile m = (MagicMissile) hero.sprite.parent.recycle(MagicMissile.class);
		m.reset(MagicMissile.FIRE, from, target.pos, new Callback() {
			@Override
			public void call() {
				impact(hero, target, bouncesLeft, hit);
			}
		});
	}

	private static void impact( Hero hero, Char target, int bouncesLeft, HashSet<Char> hit ){
		hit.add(target);
		Sample.INSTANCE.play(Assets.Sounds.BURNING);

		if (!target.isAlive()){
			finish(hero);
			return;
		}

		if (target.buff(Burning.class) == null){
			//불타고 있지 않음: 주변 3x3 발화 후 끝
			int w = Dungeon.level.width();
			for (int dy = -1; dy <= 1; dy++){
				for (int dx = -1; dx <= 1; dx++){
					int c = target.pos + dx + dy*w;
					ArisaFire.seed(c, 3);
					Char ch = Actor.findChar(c);
					if (ch != null && ArisaFire.canBurn(ch)) {
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(ch, Burning.class).reignite(ch);
					}
				}
			}
			finish(hero);
			return;
		}

		//불타고 있음: 피해 + 튕김
		target.damage(damageRoll(hero), SOURCE);
		if (!target.isAlive()){
			int heal = Math.min(healOnKill(hero), hero.HT - hero.HP);
			if (heal > 0){
				hero.HP += heal;
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
			}
		}

		if (bouncesLeft > 0){
			Char next = null;
			int bestDist = Integer.MAX_VALUE;
			int w = Dungeon.level.width();
			int tx = target.pos % w, ty = target.pos / w;
			for (Char ch : Actor.chars()){
				if (ch == hero || hit.contains(ch) || !ch.isAlive()) continue;
				if (ch.alignment != Char.Alignment.ENEMY) continue;
				int cx = ch.pos % w, cy = ch.pos / w;
				if (Math.abs(cx - tx) > 3 || Math.abs(cy - ty) > 3) continue; //7x7 안
				int d = Dungeon.level.distance(target.pos, ch.pos);
				if (d < bestDist){
					bestDist = d;
					next = ch;
				}
			}
			if (next != null){
				fly(hero, target.pos, next, bouncesLeft - 1, hit);
				return;
			}
		}
		finish(hero);
	}

	private static void finish( Hero hero ){
		hero.spendAndNext(1f);
	}
}

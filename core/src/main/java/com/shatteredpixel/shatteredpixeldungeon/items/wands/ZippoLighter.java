/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa.ArisaFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa.ArisaSinZone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

/**
 * [Manosaba] 시토 아리사의 지포 라이터: 화염 폭발 지팡이.
 * - 충전이 빠름
 * - 쓸수록 저절로 강화됨 (최대 +10, 강화 주문서로도 +10까지만)
 * - 아리사의 불을 냄: 바닥 아이템은 안 타고, 아리사·아군·NPC에게는 불이 붙지 않음
 */
public class ZippoLighter extends WandOfFireblast {

	{
		unique = true;
		bones = false;
	}

	public static final int MAX_LEVEL = 10;
	//이만큼 쓸 때마다 +1
	public static final int USES_PER_LEVEL = 5;

	//라이터 기름 보충 특성: 4/3번
	public static int usesPerLevel(){
		if (Dungeon.hero == null) return USES_PER_LEVEL;
		return USES_PER_LEVEL - Dungeon.hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ARISA_LIGHTER_FLUID);
	}

	//식사·기름 냄새 특성 등으로 충전
	public void gainCharge( float amount ){
		if (charger != null) charger.gainCharge(amount);
	}
	//충전 속도 (보통 지팡이 0.875, 작을수록 빠름)
	private static final float CHARGE_FACTOR = 0.6f;

	private int uses = 0;
	private boolean inCharge = false;

	@Override
	public void charge( Char owner ) {
		//charge(owner, factor)가 다시 charge(owner)를 부르므로 한 번만 감쌈
		if (inCharge){
			super.charge(owner);
			return;
		}
		inCharge = true;
		super.charge(owner, CHARGE_FACTOR);
		inCharge = false;
	}

	@Override
	public boolean isUpgradable() {
		return level() < MAX_LEVEL;
	}

	@Override
	public void wandUsed() {
		super.wandUsed();
		if (level() >= MAX_LEVEL) return;
		uses++;
		if (uses >= usesPerLevel()){
			uses = 0;
			upgrade();
			if (curUser != null && curUser.sprite != null){
				curUser.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "level_up"));
			}
			GLog.p(Messages.get(this, "upgraded", level()));
		}
	}

	@Override
	public void onZap(Ballistica bolt) {

		ArrayList<Char> affectedChars = new ArrayList<>();
		ArrayList<Integer> adjacentCells = new ArrayList<>();
		int amount = 1 + chargesPerCast();
		for( int cell : cone.cells ){

			if (cell == bolt.sourcePos){
				continue;
			}

			if (Dungeon.level.map[cell] == Terrain.DOOR){
				Level.set(cell, Terrain.OPEN_DOOR);
				GameScene.updateMap(cell);
			}

			//아리사 불은 아이템을 태우지 않으므로 바로 옆 칸 아이템도 그대로 둠
			if (Dungeon.level.adjacent(bolt.sourcePos, cell)
					&& !(Dungeon.level.flamable[cell] || Dungeon.level.solid[cell])){
				adjacentCells.add(cell);
			} else {
				ArisaFire.seed( cell, amount );
			}

			//[Manosaba] 불타는 죄: 쏜 자리에 꺼지지 않는 불타는 지대
			if (curUser != null && ArisaSinZone.active(curUser)){
				ArisaSinZone.place(cell, curUser);
			}

			Char ch = Actor.findChar( cell );
			if (ch != null && ch != curUser && ch.alignment != Char.Alignment.ALLY) {
				affectedChars.add(ch);
			}
		}

		if (cone.cells.isEmpty()){
			adjacentCells.add(bolt.sourcePos);
		}

		for (int cell : adjacentCells){
			for (int i : PathFinder.NEIGHBOURS8){
				if (Dungeon.level.trueDistance(cell+i, bolt.collisionPos) < Dungeon.level.trueDistance(cell, bolt.collisionPos)
						&& Dungeon.level.flamable[cell+i]){
					ArisaFire.seed( cell+i, amount );
				}
			}
		}

		for ( Char ch : affectedChars ){
			wandProc(ch, chargesPerCast());
			ch.damage(damageRoll(), this);
			if (ch.isActive() && ArisaFire.canBurn(ch)) {
				Buff.affect(ch, Burning.class).reignite(ch);
				switch (chargesPerCast()) {
					case 1:
						break;
					case 2:
						Buff.affect(ch, Cripple.class, 4f);
						break;
					case 3:
						Buff.affect(ch, Paralysis.class, 4f);
						break;
				}
			}
		}
	}

	//[Manosaba] 불타는 죄 특성: 자기 자리에 쓰면 주위 5x5/7x7/9x9에 불타는 지대 (충전 1칸)
	public boolean canSelfZone( Hero hero ){
		return ArisaSinZone.active(hero) && hero.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ARISA_SELF_ZONE);
	}

	public void selfZone( Hero hero ){
		if (curCharges <= 0){
			GLog.w( Messages.get(Wand.class, "fizzles") );
			return;
		}
		int r = 1 + hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ARISA_SELF_ZONE);
		int w = Dungeon.level.width();
		int px = hero.pos % w, py = hero.pos / w;
		for (int y = py - r; y <= py + r; y++){
			for (int x = px - r; x <= px + r; x++){
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				ArisaSinZone.place(x + y*w, hero);
			}
		}
		hero.sprite.operate(hero.pos);
		hero.sprite.emitter().burst(com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle.FACTORY, 12);
		com.watabou.noosa.audio.Sample.INSTANCE.play(com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.BURNING);
		curCharges--;
		uses++;
		if (level() < MAX_LEVEL && uses >= usesPerLevel()){
			uses = 0;
			upgrade();
			GLog.p(Messages.get(this, "upgraded", level()));
		}
		updateQuickslot();
		hero.spendAndNext(1f);
	}

	@Override
	public String desc() {
		String d = Messages.get(this, "desc");
		if (level() < MAX_LEVEL){
			d += "\n\n" + Messages.get(this, "growth", Math.max(1, usesPerLevel() - uses), MAX_LEVEL);
		} else {
			d += "\n\n" + Messages.get(this, "growth_max", MAX_LEVEL);
		}
		return d;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("zippo_uses", uses);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		uses = bundle.getInt("zippo_uses");
	}
}

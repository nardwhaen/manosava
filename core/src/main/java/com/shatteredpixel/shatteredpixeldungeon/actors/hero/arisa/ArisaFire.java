/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.arisa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

/**
 * [Manosaba] 아리사의 불: 겉보기·화상은 보통 불과 같지만
 * 바닥 아이템은 태우지 않고, 아리사·아군·NPC에게는 불이 붙지 않음. 풀숲은 보통 불처럼 타서 번짐.
 */
public class ArisaFire extends Fire {

	@Override
	protected void evolve() {

		boolean[] flamable = Dungeon.level.flamable;
		int cell;
		int fire;

		Freezing freeze = (Freezing)Dungeon.level.blobs.get( Freezing.class );

		boolean observe = false;

		for (int i = area.left-1; i <= area.right; i++) {
			for (int j = area.top-1; j <= area.bottom; j++) {
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0) {

					if (freeze != null && freeze.volume > 0 && freeze.cur[cell] > 0){
						freeze.clear(cell);
						off[cell] = cur[cell] = 0;
						continue;
					}

					burnArisa( cell );

					fire = cur[cell] - 1;
					if (fire <= 0 && flamable[cell]) {
						Dungeon.level.destroy( cell );
						observe = true;
						GameScene.updateMap( cell );
					}

				} else if (freeze == null || freeze.volume <= 0 || freeze.cur[cell] <= 0) {

					if (flamable[cell]
							&& (cur[cell-1] > 0
							|| cur[cell+1] > 0
							|| cur[cell-Dungeon.level.width()] > 0
							|| cur[cell+Dungeon.level.width()] > 0)) {
						fire = 4;
						burnArisa( cell );
						area.union(i, j);
					} else {
						fire = 0;
					}

				} else {
					fire = 0;
				}

				volume += (off[cell] = fire);
			}
		}

		if (observe) {
			Dungeon.observe();
		}
	}

	//적에게만 화상, 아이템은 그대로, 식물은 시듦
	public static void burnArisa( int pos ){
		Char ch = Actor.findChar( pos );
		if (ch != null && canBurn(ch)) {
			Buff.affect( ch, Burning.class ).reignite( ch );
		}
		Plant plant = Dungeon.level.plants.get( pos );
		if (plant != null){
			plant.wither();
		}
	}

	public static boolean canBurn( Char ch ){
		if (ch == Dungeon.hero || ch.alignment == Char.Alignment.ALLY || ch instanceof NPC) return false;
		return !ch.isImmune(Fire.class);
	}

	//한 칸에 아리사 불을 놓음 (벽 같은 막힌 칸은 건너뜀)
	public static void seed( int cell, int amount ){
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		if (Dungeon.level.solid[cell] && !Dungeon.level.flamable[cell]) return;
		GameScene.add( Blob.seed( cell, amount, ArisaFire.class ) );
	}
}

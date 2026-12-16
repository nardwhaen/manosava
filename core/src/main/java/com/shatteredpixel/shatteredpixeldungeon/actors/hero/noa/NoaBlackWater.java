/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.noa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import com.watabou.utils.SparseArray;

//[Manosaba] 마녀화(강화)로 생긴 검은 물.
// - 물과 똑같이 동작하지만, 적은 검은 물을 밟아도 몸에 붙은 불이 꺼지지 않음 (아군·노아는 꺼짐)
// - 마녀화가 끝나면 사라지고 원래 바닥으로 돌아감
// - 칸마다 (원래 지형 + 1)을 기억함
public class NoaBlackWater extends NoaMarkBlob {

	public static void mark( int cell, int originalTerrain ){
		NoaBlackWater b = Noa.seed(cell, NoaBlackWater.class);
		b.put(cell, originalTerrain + 1);
	}

	public static boolean isBlack( int cell ){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		NoaBlackWater b = Noa.blob(NoaBlackWater.class);
		return b != null && b.get(cell) > 0 && Dungeon.level.map[cell] == Terrain.WATER;
	}

	//적이 검은 물 위에 있으면 불이 꺼지지 않음
	public static boolean keepsFire( Char ch ){
		return ch != null && ch.alignment == Char.Alignment.ENEMY && isBlack(ch.pos);
	}

	//검은 물을 모두 원래 바닥으로 되돌림
	public static void clearAll(){
		if (Dungeon.level == null) return;
		NoaBlackWater b = Noa.blob(NoaBlackWater.class);
		if (b == null || b.cur == null || b.volume <= 0) return;
		b.revertAll();
	}

	private void revertAll(){
		for (int cell = 0; cell < cur.length; cell++){
			if (cur[cell] <= 0) continue;
			int orig = cur[cell] - 1;
			if (Dungeon.level.map[cell] == Terrain.WATER){
				Level.set(cell, orig);
				Noa.updateCell(cell);
			}
			cur[cell] = 0;
			if (off != null) off[cell] = 0;
		}
		volume = 0;
	}

	@Override
	protected void evolve() {
		//마녀화가 끝난 뒤 이 층에 다시 왔을 때 등: 마녀화 중이 아니면 바로 되돌림
		if (Dungeon.hero == null || Dungeon.hero.buff(NoaWitchForm.class) == null){
			revertAll();
			return;
		}
		super.evolve();
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.add( new Darkness() );
	}

	//[Manosaba] 물 그림만 검게 칠하는 덮개 (타일 아래 층에 붙여서 물가 바닥은 안 칠해짐)
	private class Darkness extends Group {
		private final SparseArray<ColorBlock> blocks = new SparseArray<>();

		@Override
		public void update() {
			super.update();
			if (Dungeon.level == null || cur == null) return;
			for (int cell : blocks.keyArray()){
				if (cell >= cur.length || cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.WATER){
					blocks.get(cell).killAndErase();
					blocks.remove(cell);
				}
			}
			if (volume <= 0) return;
			for (int cell = 0; cell < cur.length; cell++){
				if (cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.WATER) continue;
				ColorBlock c = blocks.get(cell);
				if (c == null){
					c = new ColorBlock(DungeonTilemap.SIZE, DungeonTilemap.SIZE, 0xFF0A0A10);
					PointF p = DungeonTilemap.tileToWorld(cell);
					c.x = p.x; c.y = p.y;
					c.alpha(0.75f);
					blocks.put(cell, c);
					com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWaterVisual(c);
				}
				c.visible = Dungeon.level.visited[cell] || Dungeon.level.heroFOV[cell];
			}
		}

		@Override
		public void destroy() {
			for (int cell : blocks.keyArray()) blocks.get(cell).killAndErase();
			blocks.clear();
			super.destroy();
		}
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}

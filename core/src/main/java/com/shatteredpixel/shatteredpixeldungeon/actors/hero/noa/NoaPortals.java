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


package com.shatteredpixel.shatteredpixeldungeon.actors.hero.noa;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

/**
 * 어디로든 문: 같은 층의 포탈 (최대 2개). 값은 그린 순서 (작을수록 오래됨).
 */
public class NoaPortals extends NoaMarkBlob {

	private int counter = 0;

	public int count(){
		int n = 0;
		for (int c = 0; c < Dungeon.level.length(); c++) if (get(c) > 0) n++;
		return n;
	}

	public int other( int cell ){
		for (int c = 0; c < Dungeon.level.length(); c++){
			if (c != cell && get(c) > 0) return c;
		}
		return -1;
	}

	public void add( int cell ){
		//2개가 있으면 가장 오래된 포탈을 지움
		while (count() >= 2){
			int oldest = -1;
			for (int c = 0; c < Dungeon.level.length(); c++){
				if (get(c) > 0 && (oldest == -1 || get(c) < get(oldest))) oldest = c;
			}
			if (oldest == -1) break;
			remove(oldest);
		}
		counter++;
		Level.set(cell, Terrain.DOOR);
		Noa.updateCell(cell);
		put(cell, counter);
	}

	public void remove( int cell ){
		put(cell, 0);
		if (Actor.findChar(cell) == null && Dungeon.level.heaps.get(cell) == null){
			Level.set(cell, Terrain.WALL);
			Noa.updateCell(cell);
		}
	}

	//[Manosaba] 포탈 모습: 기본 나무문 대신 노아가 그린 문으로 덮어 그림 + 무지개 반짝이
	// - 정면 벽(아래가 열린 칸): 벽돌 위에 무지개 물감이 흐르는 아치 문 (effects/noa_portal.png 0번 칸)
	// - 세로 벽(위아래가 벽): 길쭉한 문을 산 모양 지그재그 무지개로 (1번 = 위 벽 칸에 걸친 윗부분, 2번 = 문 칸의 아랫부분)
	// - 누가 문 위에 서서 열린 문이 되면 덮개를 숨겨 원래 열린 문이 보이게 함
	public static final String TEXTURE = "effects/noa_portal.png";

	@Override
	public void use( com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( SPARKLE, 0.18f );
		emitter.add( new PortalOverlay() );
	}

	private class PortalOverlay extends com.watabou.noosa.Group {
		private final com.watabou.utils.SparseArray<com.watabou.noosa.Group> shown = new com.watabou.utils.SparseArray<>();
		private final com.watabou.noosa.TextureFilm film;
		{
			com.watabou.noosa.Image probe = new com.watabou.noosa.Image(TEXTURE);
			film = new com.watabou.noosa.TextureFilm(probe.texture, 16, 16);
		}

		@Override
		public void update() {
			super.update();
			if (Dungeon.level == null || cur == null) return;
			int w = Dungeon.level.width();
			for (int cell : shown.keyArray()){
				if (cell >= cur.length || cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.DOOR){
					shown.get(cell).killAndErase();
					shown.remove(cell);
				}
			}
			if (volume <= 0) return;
			for (int cell = 0; cell < cur.length; cell++){
				if (cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.DOOR) continue;
				com.watabou.noosa.Group g = shown.get(cell);
				if (g == null){
					g = new com.watabou.noosa.Group();
					com.watabou.utils.PointF p = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileToWorld(cell);
					//위아래가 모두 벽인 세로 벽에서만 옆에서 본 길쭉한 문으로 그림 (위가 바닥인 아래쪽 벽 등은 정면 문으로 덮음)
					boolean side = cell + w < Dungeon.level.length() && cell - w >= 0
							&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(Dungeon.level.map[cell + w])
							&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(Dungeon.level.map[cell - w]);
					if (side){
						com.watabou.noosa.Image top = new com.watabou.noosa.Image(TEXTURE);
						top.frame(film.get(1)); top.x = p.x; top.y = p.y - 16;
						com.watabou.noosa.Image bottom = new com.watabou.noosa.Image(TEXTURE);
						bottom.frame(film.get(2)); bottom.x = p.x; bottom.y = p.y;
						g.add(top); g.add(bottom);
					} else {
						//원래 나무문을 가리도록 지금 층의 벽돌 벽을 먼저 깔고 그 위에 그린 문
						com.watabou.noosa.Image wall = new com.watabou.noosa.Image(Dungeon.level.tilesTex());
						wall.frame(new com.watabou.noosa.TextureFilm(wall.texture, 16, 16).get(com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.RAISED_WALL));
						wall.x = p.x; wall.y = p.y;
						com.watabou.noosa.Image door = new com.watabou.noosa.Image(TEXTURE);
						door.frame(film.get(0)); door.x = p.x; door.y = p.y;
						g.add(wall); g.add(door);
					}
					shown.put(cell, g);
					add(g);
				}
				g.visible = Dungeon.level.visited[cell] || Dungeon.level.heroFOV[cell];
			}
		}
	}

	//문 둘레에서 깜빡이며 떠도는 무지개 반짝이
	private static final com.watabou.noosa.particles.Emitter.Factory SPARKLE = new com.watabou.noosa.particles.Emitter.Factory() {
		private final int[] COLORS = {0xF04650, 0xFFA03C, 0xFFE250, 0x6ED26E, 0x50AAF5, 0xB46EF0};
		@Override
		public void emit( com.watabou.noosa.particles.Emitter emitter, int index, float x, float y ) {
			com.watabou.noosa.particles.PixelParticle pp = (com.watabou.noosa.particles.PixelParticle) emitter.recycle(com.watabou.noosa.particles.PixelParticle.Shrinking.class);
			pp.reset(x, y - 4, COLORS[com.watabou.utils.Random.Int(COLORS.length)], 1.5f, com.watabou.utils.Random.Float(0.5f, 1f));
			pp.speed.set(com.watabou.utils.Random.Float(-3f, 3f), com.watabou.utils.Random.Float(-5f, 1f));
		}
		//빛 섞기를 켜면 같은 묶음에 든 문 그림까지 하얗게 바래서 끔
		@Override
		public boolean lightMode() {
			return false;
		}
	};

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("counter", counter);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		counter = bundle.getInt("counter");
	}
}

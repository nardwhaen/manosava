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
	// - 원래 나무문이 그려지는 칸·층과 똑같이 무지개 문 조각을 그려서 벽 뒤에 자연스럽게 들어가게 함 (PortalOverlay 참고)
	// - 누가 문 위에 서서 열린 문이 되면 덮개를 숨겨 원래 열린 문이 보이게 함
	public static final String TEXTURE = "effects/noa_portal.png";

	@Override
	public void use( com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( SPARKLE, 0.18f );
		emitter.add( new PortalOverlay() );
	}

	private class PortalOverlay extends com.watabou.noosa.Group {
		//[Manosaba] 원래 문 그림과 똑같은 자리·층에 무지개 판을 그림 (지형층 = 문 칸 본체, 벽층 = 문 윗머리·옆문 조각)
		// noa_portal.png 칸: 0 정면문(위가 바닥) 1 (안 씀) 2 문 윗머리(위 칸이 바닥) 3 위 벽 칸의 좁은 문(아래가 바닥)
		//                  4 위 벽 칸의 좁은 문(아래도 벽) 5 문 칸의 좁은 문 아랫부분(위가 벽) 6 벽 턱 윗선까지 오는 짧은 정면 문(위가 바닥, 아래가 벽) 7 그 문의 윗머리
		private final com.watabou.utils.SparseArray<com.watabou.noosa.Image[]> shown = new com.watabou.utils.SparseArray<>();
		private final com.watabou.noosa.TextureFilm film;
		{
			com.watabou.noosa.Image probe = new com.watabou.noosa.Image(TEXTURE);
			film = new com.watabou.noosa.TextureFilm(probe.texture, 16, 16);
		}

		private com.watabou.noosa.Image piece(int frame, float x, float y){
			com.watabou.noosa.Image img = new com.watabou.noosa.Image(TEXTURE);
			img.frame(film.get(frame)); img.x = x; img.y = y;
			return img;
		}

		private void removeCell(int cell){
			com.watabou.noosa.Image[] parts = shown.get(cell);
			if (parts != null) for (com.watabou.noosa.Image im : parts) if (im != null) im.killAndErase();
			shown.remove(cell);
		}

		@Override
		public void update() {
			super.update();
			if (Dungeon.level == null || cur == null) return;
			int w = Dungeon.level.width();
			for (int cell : shown.keyArray()){
				if (volume <= 0 || cell >= cur.length || cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.DOOR){
					removeCell(cell);
				}
			}
			if (volume <= 0) return;
			for (int cell = 0; cell < cur.length; cell++){
				if (cur[cell] <= 0 || Dungeon.level.map[cell] != Terrain.DOOR) continue;
				com.watabou.noosa.Image[] parts = shown.get(cell);
				if (parts == null){
					com.watabou.utils.PointF p = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileToWorld(cell);
					boolean wallAbove = cell - w >= 0
							&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(Dungeon.level.map[cell - w]);
					boolean wallBelow = cell + w < Dungeon.level.length()
							&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(Dungeon.level.map[cell + w]);
					com.watabou.noosa.Image body = null, cellWall = null, aboveWall;
					//원래 게임 규칙: 위가 벽이면 문 칸은 돌바닥(116)이라 본체 없음, 위가 바닥이면 정면 나무문(112)
					if (!wallAbove){
						body = piece(0, p.x, p.y);
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addTerrainVisual(body);
					}
					//아래가 벽이면 원래 게임은 문 앞에 가로 벽 턱(212)을 덮음 → 위가 바닥일 땐 벽 턱 윗선까지 오는 짧은 정면 문(6번 + 윗머리 7번)으로 그림
					if (wallBelow){
						cellWall = piece(wallAbove ? 5 : 6, p.x, p.y);
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(cellWall);
					}
					aboveWall = piece(wallAbove ? (wallBelow ? 4 : 3) : (wallBelow ? 7 : 2), p.x, p.y - 16);
					com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(aboveWall);
					parts = new com.watabou.noosa.Image[]{body, cellWall, aboveWall};
					shown.put(cell, parts);
				}
				boolean vis = Dungeon.level.visited[cell] || Dungeon.level.heroFOV[cell];
				for (com.watabou.noosa.Image im : parts) if (im != null) im.visible = vis;
			}
		}

		@Override
		public void destroy() {
			for (int cell : shown.keyArray()) removeCell(cell);
			super.destroy();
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

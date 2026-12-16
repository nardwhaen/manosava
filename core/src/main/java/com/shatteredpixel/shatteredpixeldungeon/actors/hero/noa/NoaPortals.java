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

	//[Manosaba] 포탈 칸은 영웅·아군이 아닌 캐릭터에게 벽 판정
	public static boolean blocks( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch, int cell ){
		if (ch == null || ch == Dungeon.hero || ch.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ALLY) return false;
		NoaPortals p = Noa.blob(NoaPortals.class);
		return p != null && p.volume > 0 && cell >= 0 && cell < p.cur.length && p.cur[cell] > 0;
	}

	//적 길찾기용 통행 지도: 포탈 칸을 막은 사본 (포탈이 없거나 아군이면 원래 지도 그대로)
	public static boolean[] passableFor( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ){
		boolean[] pass = Dungeon.level.passable;
		if (ch == null || ch == Dungeon.hero || ch.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ALLY) return pass;
		NoaPortals p = Noa.blob(NoaPortals.class);
		if (p == null || p.volume <= 0) return pass;
		boolean[] copy = null;
		for (int c = 0; c < p.cur.length && c < pass.length; c++){
			if (p.cur[c] > 0 && pass[c]){
				if (copy == null) copy = pass.clone();
				copy[c] = false;
			}
		}
		return copy == null ? pass : copy;
	}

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
		//                  8 윗벽(위가 벽, 아래가 바닥)일 때 벽면에 그리는 정면 문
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

		//이 층 타일셋의 타일 한 칸을 지형층(wall=false) 또는 벽층(wall=true)에 그림
		private void tile(java.util.ArrayList<com.watabou.noosa.Image> list, boolean wall, int visual, int pos){
			if (visual < 0) return;
			com.watabou.noosa.Image img = new com.watabou.noosa.Image(Dungeon.level.tilesTex());
			img.frame(new com.watabou.noosa.TextureFilm(img.texture, 16, 16).get(visual));
			com.watabou.utils.PointF tp = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileToWorld(pos);
			img.x = tp.x; img.y = tp.y;
			if (wall) com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(img);
			else com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addTerrainVisual(img);
			list.add(img);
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
					java.util.ArrayList<com.watabou.noosa.Image> list = new java.util.ArrayList<>();
					if (wallAbove && !wallBelow){
						//[Manosaba] 윗벽: 원래 게임은 옆에서 본 좁은 문이 되지만, 문 칸을 벽으로 친 모습을 다시 그리고 그 벽면에 정면 무지개 문을 그림
						// (문 때문에 생기는 옆 벽 모서리·윗칸 문틀도 벽으로 덮음)
						int[] m = Dungeon.level.map;
						int WALL = Terrain.WALL;
						int l = cell - 1, r = cell + 1, up = cell - w;
						//문 칸 바탕은 이 층의 원래 정면 문 타일(아래 4줄이 바닥 턱) → 옆 나무문처럼 문 아래에 빈 공간이 보여 떠 보이지 않음
						tile(list, false, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.RAISED_DOOR, cell);
						if (com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[l]) && l - 1 >= 0)
							tile(list, false, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.getRaisedWallTile(m[l], l, WALL, m[l + w], m[l - 1]), l);
						if (com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[r]) && r + 1 < m.length)
							tile(list, false, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.getRaisedWallTile(m[r], r, m[r + 1], m[r + w], WALL), r);
						tile(list, true, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.stitchInternalWallTile(m[up], m[up + 1], m[r], WALL, m[l], m[up - 1]), up);
						int ul = up - 1, ur = up + 1;
						if (ul - 1 >= 0 && com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[ul])
								&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[l]))
							tile(list, true, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.stitchInternalWallTile(m[ul], m[up], WALL, m[l], m[l - 1], m[ul - 1]), ul);
						if (ur + 1 < m.length && com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[ur])
								&& com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.wallStitcheable(m[r]))
							tile(list, true, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet.stitchInternalWallTile(m[ur], m[ur + 1], m[r + 1], m[r], WALL, m[up]), ur);
						//원래 정면 나무문처럼 위 칸 아래쪽에 문 윗머리(2번)까지 그려서 위가 잘려 보이지 않게
						com.watabou.noosa.Image door = piece(0, p.x, p.y);
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addTerrainVisual(door);
						list.add(door);
						com.watabou.noosa.Image doorTop = piece(2, p.x, p.y - 16);
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(doorTop);
						list.add(doorTop);
						//[Manosaba] 문 너머(벽 속)는 안 보이는 곳이라 일반 문처럼 문 윗부분에 그림자: 위에서 아래로 옅어지는 검은 띠
						for (int y = -4; y <= 4; y++){
							float a = 0.9f - (y + 4) * 0.1f;
							com.watabou.noosa.ColorBlock sh = new com.watabou.noosa.ColorBlock(12, 1, 0xFF000000);
							sh.x = p.x + 2; sh.y = p.y + y; sh.alpha(a);
							com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(sh);
							list.add(sh);
						}
					} else {
						//원래 게임 규칙: 위가 벽이면 문 칸은 돌바닥(116)이라 본체 없음, 위가 바닥이면 정면 나무문(112)
						if (!wallAbove){
							com.watabou.noosa.Image body = piece(0, p.x, p.y);
							com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addTerrainVisual(body);
							list.add(body);
						}
						//아래가 벽이면 원래 게임은 문 앞에 가로 벽 턱(212)을 덮음 → 위가 바닥일 땐 벽 턱 윗선까지 오는 짧은 정면 문(6번 + 윗머리 7번)으로 그림
						if (wallBelow){
							com.watabou.noosa.Image cellWall = piece(wallAbove ? 5 : 6, p.x, p.y);
							com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(cellWall);
							list.add(cellWall);
						}
						com.watabou.noosa.Image aboveWall = piece(wallAbove ? (wallBelow ? 4 : 3) : (wallBelow ? 7 : 2), p.x, p.y - 16);
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addWallVisual(aboveWall);
						list.add(aboveWall);
					}
					parts = list.toArray(new com.watabou.noosa.Image[0]);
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

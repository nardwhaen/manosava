/*
 * Manosaba Pixel Dungeon (Shattered Pixel Dungeon 모드, GPLv3)
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

//[Manosaba] 영웅 선택 화면(벌집)에 나오는 캐릭터 목록. 죄수번호 순서.
// 새 캐릭터를 만들면 그 줄의 null을 HeroClass로 바꾸고, 14·15번째 캐릭터는 줄을 하나 더 넣으면 됨.
// 벌집 배치는 인원수에 맞춰 자동으로 계산됨 (HeroSelectScene.layoutHoneycomb).
public class ManosabaRoster {

	public static class Entry {
		public final String key;      //메시지 키: scenes.heroselectscene.roster_<key>
		public final HeroClass cls;   //아직 안 만들었으면 null → 회색 물음표 칸

		Entry(String key, HeroClass cls){
			this.key = key;
			this.cls = cls;
		}
	}

	public static final Entry[] ENTRIES = {
			new Entry("ema",     null),              //658 사쿠라바 에마
			new Entry("hiro",    null),              //659 니카이도 히로
			new Entry("anan",    null),              //660 나츠메 안안
			new Entry("noa",     HeroClass.MAGE),    //661 죠가사키 노아
			new Entry("leia",    null),              //662 하스미 레이아
			new Entry("miria",   null),              //663 사에키 미리아
			new Entry("margo",   null),              //664 호쇼 마고
			new Entry("nanoka",  null),              //665 쿠로베 나노카
			new Entry("alisa",   HeroClass.ARISA),              //666 시토 아리사
			new Entry("sherry",  HeroClass.WARRIOR), //667 타치바나 셰리
			new Entry("hanna",   null),              //668 토노 한나
			new Entry("coco",    null),              //669 사와타리 코코
			new Entry("meruru",  null),              //670 히카미 메루루
	};
}

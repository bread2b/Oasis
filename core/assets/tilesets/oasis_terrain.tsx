<?xml version="1.0" encoding="UTF-8"?>
<tileset version="1.10" tiledversion="1.11.2" name="oasis_terrain" tilewidth="16" tileheight="16" tilecount="240" columns="16">
 <properties>
  <property name="palette" value="oasis_palette_c (57 colours)"/>
  <property name="note" value="Water-pair transition tiles have a baked 2-frame animation; water corners are opaque (no under-layer needed). decor tiles are alpha sprites: put them on an upper layer."/>
 </properties>
 <image source="oasis_terrain.png" width="256" height="240"/>
 <tile id="0" type="sand">
  <properties>
   <property name="name" value="sand_0"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="1" type="sand">
  <properties>
   <property name="name" value="sand_1"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="2" type="sand">
  <properties>
   <property name="name" value="sand_2"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="3" type="sand">
  <properties>
   <property name="name" value="sand_3"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="4" type="sand" probability="0.5">
  <properties>
   <property name="name" value="sand_4"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="5" type="sand" probability="0.35">
  <properties>
   <property name="name" value="sand_5"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="6" type="wet_sand">
  <properties>
   <property name="name" value="wet_sand_0"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="7" type="wet_sand">
  <properties>
   <property name="name" value="wet_sand_1"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="8" type="wet_sand">
  <properties>
   <property name="name" value="wet_sand_2"/>
   <property name="terrain" value="sand"/>
  </properties>
 </tile>
 <tile id="9" type="dune">
  <properties>
   <property name="name" value="dune_0"/>
   <property name="terrain" value="dune"/>
  </properties>
 </tile>
 <tile id="10" type="dune">
  <properties>
   <property name="name" value="dune_1"/>
   <property name="terrain" value="dune"/>
  </properties>
 </tile>
 <tile id="11" type="dune">
  <properties>
   <property name="name" value="dune_2"/>
   <property name="terrain" value="dune"/>
  </properties>
 </tile>
 <tile id="12" type="dune">
  <properties>
   <property name="name" value="dune_3"/>
   <property name="terrain" value="dune"/>
  </properties>
 </tile>
 <tile id="16" type="grass">
  <properties>
   <property name="name" value="grass_0"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="17" type="grass">
  <properties>
   <property name="name" value="grass_1"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="18" type="grass">
  <properties>
   <property name="name" value="grass_2"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="19" type="grass">
  <properties>
   <property name="name" value="grass_3"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="20" type="grass" probability="0.25">
  <properties>
   <property name="name" value="grass_flower_0"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="21" type="grass" probability="0.25">
  <properties>
   <property name="name" value="grass_flower_1"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="22" type="grass" probability="0.35">
  <properties>
   <property name="name" value="grass_clover_0"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="23" type="grass" probability="0.35">
  <properties>
   <property name="name" value="grass_clover_1"/>
   <property name="terrain" value="grass"/>
  </properties>
 </tile>
 <tile id="24" type="path">
  <properties>
   <property name="name" value="path_0"/>
   <property name="terrain" value="dirt"/>
  </properties>
 </tile>
 <tile id="25" type="path">
  <properties>
   <property name="name" value="path_1"/>
   <property name="terrain" value="dirt"/>
  </properties>
 </tile>
 <tile id="26" type="path">
  <properties>
   <property name="name" value="path_2"/>
   <property name="terrain" value="dirt"/>
  </properties>
 </tile>
 <tile id="27" type="path">
  <properties>
   <property name="name" value="path_3"/>
   <property name="terrain" value="dirt"/>
  </properties>
 </tile>
 <tile id="28" type="farm_dry">
  <properties>
   <property name="name" value="farm_dry_0"/>
   <property name="soil" value="dry"/>
  </properties>
 </tile>
 <tile id="29" type="farm_dry">
  <properties>
   <property name="name" value="farm_dry_1"/>
   <property name="soil" value="dry"/>
  </properties>
 </tile>
 <tile id="30" type="farm_dry">
  <properties>
   <property name="name" value="farm_dry_furrow_0"/>
   <property name="soil" value="dry"/>
   <property name="furrow" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="31" type="farm_dry">
  <properties>
   <property name="name" value="farm_dry_furrow_1"/>
   <property name="soil" value="dry"/>
   <property name="furrow" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="32" type="farm_wet">
  <properties>
   <property name="name" value="farm_wet_0"/>
   <property name="soil" value="wet"/>
  </properties>
 </tile>
 <tile id="33" type="farm_wet">
  <properties>
   <property name="name" value="farm_wet_1"/>
   <property name="soil" value="wet"/>
  </properties>
 </tile>
 <tile id="34" type="farm_wet">
  <properties>
   <property name="name" value="farm_wet_furrow_0"/>
   <property name="soil" value="wet"/>
   <property name="furrow" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="35" type="farm_wet">
  <properties>
   <property name="name" value="farm_wet_furrow_1"/>
   <property name="soil" value="wet"/>
   <property name="furrow" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="36" type="water">
  <properties>
   <property name="name" value="water_0_f0"/>
   <property name="terrain" value="water"/>
   <property name="solid" type="bool" value="true"/>
  </properties>
  <animation>
   <frame tileid="36" duration="450"/>
   <frame tileid="37" duration="450"/>
  </animation>
 </tile>
 <tile id="37" type="water">
  <properties>
   <property name="name" value="water_0_f1"/>
   <property name="terrain" value="water"/>
   <property name="solid" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="38" type="water">
  <properties>
   <property name="name" value="water_1_f0"/>
   <property name="terrain" value="water"/>
   <property name="solid" type="bool" value="true"/>
  </properties>
  <animation>
   <frame tileid="38" duration="450"/>
   <frame tileid="39" duration="450"/>
  </animation>
 </tile>
 <tile id="39" type="water">
  <properties>
   <property name="name" value="water_1_f1"/>
   <property name="terrain" value="water"/>
   <property name="solid" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="49" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_01"/>
   <property name="corners" value="2,1,1,1"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="50" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_02"/>
   <property name="corners" value="1,2,1,1"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="51" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_03"/>
   <property name="corners" value="2,2,1,1"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="52" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_04"/>
   <property name="corners" value="1,1,2,1"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="53" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_05"/>
   <property name="corners" value="2,1,2,1"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="54" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_06"/>
   <property name="corners" value="1,2,2,1"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="55" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_07"/>
   <property name="corners" value="2,2,2,1"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="56" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_08"/>
   <property name="corners" value="1,1,1,2"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="57" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_09"/>
   <property name="corners" value="2,1,1,2"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="58" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_10"/>
   <property name="corners" value="1,2,1,2"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="59" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_11"/>
   <property name="corners" value="2,2,1,2"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="60" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_12"/>
   <property name="corners" value="1,1,2,2"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="61" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_13"/>
   <property name="corners" value="2,1,2,2"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="62" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_0_14"/>
   <property name="corners" value="1,2,2,2"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="65" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_01"/>
   <property name="corners" value="2,1,1,1"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="66" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_02"/>
   <property name="corners" value="1,2,1,1"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="67" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_03"/>
   <property name="corners" value="2,2,1,1"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="68" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_04"/>
   <property name="corners" value="1,1,2,1"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="69" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_05"/>
   <property name="corners" value="2,1,2,1"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="70" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_06"/>
   <property name="corners" value="1,2,2,1"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="71" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_07"/>
   <property name="corners" value="2,2,2,1"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="72" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_08"/>
   <property name="corners" value="1,1,1,2"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="73" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_09"/>
   <property name="corners" value="2,1,1,2"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="74" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_10"/>
   <property name="corners" value="1,2,1,2"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="75" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_11"/>
   <property name="corners" value="2,2,1,2"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="76" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_12"/>
   <property name="corners" value="1,1,2,2"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="77" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_13"/>
   <property name="corners" value="2,1,2,2"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="78" type="trans_sand_grass">
  <properties>
   <property name="name" value="sand_grass_1_14"/>
   <property name="corners" value="1,2,2,2"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="sand_grass"/>
  </properties>
 </tile>
 <tile id="81" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_01"/>
   <property name="corners" value="2,3,3,3"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="81" duration="450"/>
   <frame tileid="97" duration="450"/>
  </animation>
 </tile>
 <tile id="82" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_02"/>
   <property name="corners" value="3,2,3,3"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="82" duration="450"/>
   <frame tileid="98" duration="450"/>
  </animation>
 </tile>
 <tile id="83" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_03"/>
   <property name="corners" value="2,2,3,3"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="83" duration="450"/>
   <frame tileid="99" duration="450"/>
  </animation>
 </tile>
 <tile id="84" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_04"/>
   <property name="corners" value="3,3,2,3"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="84" duration="450"/>
   <frame tileid="100" duration="450"/>
  </animation>
 </tile>
 <tile id="85" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_05"/>
   <property name="corners" value="2,3,2,3"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="85" duration="450"/>
   <frame tileid="101" duration="450"/>
  </animation>
 </tile>
 <tile id="86" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_06"/>
   <property name="corners" value="3,2,2,3"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="86" duration="450"/>
   <frame tileid="102" duration="450"/>
  </animation>
 </tile>
 <tile id="87" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_07"/>
   <property name="corners" value="2,2,2,3"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="87" duration="450"/>
   <frame tileid="103" duration="450"/>
  </animation>
 </tile>
 <tile id="88" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_08"/>
   <property name="corners" value="3,3,3,2"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="88" duration="450"/>
   <frame tileid="104" duration="450"/>
  </animation>
 </tile>
 <tile id="89" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_09"/>
   <property name="corners" value="2,3,3,2"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="89" duration="450"/>
   <frame tileid="105" duration="450"/>
  </animation>
 </tile>
 <tile id="90" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_10"/>
   <property name="corners" value="3,2,3,2"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="90" duration="450"/>
   <frame tileid="106" duration="450"/>
  </animation>
 </tile>
 <tile id="91" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_11"/>
   <property name="corners" value="2,2,3,2"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="91" duration="450"/>
   <frame tileid="107" duration="450"/>
  </animation>
 </tile>
 <tile id="92" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_12"/>
   <property name="corners" value="3,3,2,2"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="92" duration="450"/>
   <frame tileid="108" duration="450"/>
  </animation>
 </tile>
 <tile id="93" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_13"/>
   <property name="corners" value="2,3,2,2"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="93" duration="450"/>
   <frame tileid="109" duration="450"/>
  </animation>
 </tile>
 <tile id="94" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f0_14"/>
   <property name="corners" value="3,2,2,2"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="94" duration="450"/>
   <frame tileid="110" duration="450"/>
  </animation>
 </tile>
 <tile id="97" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_01"/>
   <property name="corners" value="2,3,3,3"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="98" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_02"/>
   <property name="corners" value="3,2,3,3"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="99" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_03"/>
   <property name="corners" value="2,2,3,3"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="100" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_04"/>
   <property name="corners" value="3,3,2,3"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="101" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_05"/>
   <property name="corners" value="2,3,2,3"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="102" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_06"/>
   <property name="corners" value="3,2,2,3"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="103" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_07"/>
   <property name="corners" value="2,2,2,3"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="104" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_08"/>
   <property name="corners" value="3,3,3,2"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="105" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_09"/>
   <property name="corners" value="2,3,3,2"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="106" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_10"/>
   <property name="corners" value="3,2,3,2"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="107" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_11"/>
   <property name="corners" value="2,2,3,2"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="108" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_12"/>
   <property name="corners" value="3,3,2,2"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="109" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_13"/>
   <property name="corners" value="2,3,2,2"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="110" type="trans_grass_water">
  <properties>
   <property name="name" value="grass_water_0f1_14"/>
   <property name="corners" value="3,2,2,2"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="grass_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="113" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_01"/>
   <property name="corners" value="1,3,3,3"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="113" duration="450"/>
   <frame tileid="129" duration="450"/>
  </animation>
 </tile>
 <tile id="114" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_02"/>
   <property name="corners" value="3,1,3,3"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="114" duration="450"/>
   <frame tileid="130" duration="450"/>
  </animation>
 </tile>
 <tile id="115" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_03"/>
   <property name="corners" value="1,1,3,3"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="115" duration="450"/>
   <frame tileid="131" duration="450"/>
  </animation>
 </tile>
 <tile id="116" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_04"/>
   <property name="corners" value="3,3,1,3"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="116" duration="450"/>
   <frame tileid="132" duration="450"/>
  </animation>
 </tile>
 <tile id="117" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_05"/>
   <property name="corners" value="1,3,1,3"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="117" duration="450"/>
   <frame tileid="133" duration="450"/>
  </animation>
 </tile>
 <tile id="118" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_06"/>
   <property name="corners" value="3,1,1,3"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="118" duration="450"/>
   <frame tileid="134" duration="450"/>
  </animation>
 </tile>
 <tile id="119" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_07"/>
   <property name="corners" value="1,1,1,3"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="119" duration="450"/>
   <frame tileid="135" duration="450"/>
  </animation>
 </tile>
 <tile id="120" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_08"/>
   <property name="corners" value="3,3,3,1"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="120" duration="450"/>
   <frame tileid="136" duration="450"/>
  </animation>
 </tile>
 <tile id="121" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_09"/>
   <property name="corners" value="1,3,3,1"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="121" duration="450"/>
   <frame tileid="137" duration="450"/>
  </animation>
 </tile>
 <tile id="122" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_10"/>
   <property name="corners" value="3,1,3,1"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="122" duration="450"/>
   <frame tileid="138" duration="450"/>
  </animation>
 </tile>
 <tile id="123" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_11"/>
   <property name="corners" value="1,1,3,1"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="123" duration="450"/>
   <frame tileid="139" duration="450"/>
  </animation>
 </tile>
 <tile id="124" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_12"/>
   <property name="corners" value="3,3,1,1"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="124" duration="450"/>
   <frame tileid="140" duration="450"/>
  </animation>
 </tile>
 <tile id="125" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_13"/>
   <property name="corners" value="1,3,1,1"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="125" duration="450"/>
   <frame tileid="141" duration="450"/>
  </animation>
 </tile>
 <tile id="126" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f0_14"/>
   <property name="corners" value="3,1,1,1"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
  <animation>
   <frame tileid="126" duration="450"/>
   <frame tileid="142" duration="450"/>
  </animation>
 </tile>
 <tile id="129" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_01"/>
   <property name="corners" value="1,3,3,3"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="130" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_02"/>
   <property name="corners" value="3,1,3,3"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="131" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_03"/>
   <property name="corners" value="1,1,3,3"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="132" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_04"/>
   <property name="corners" value="3,3,1,3"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="133" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_05"/>
   <property name="corners" value="1,3,1,3"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="134" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_06"/>
   <property name="corners" value="3,1,1,3"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="135" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_07"/>
   <property name="corners" value="1,1,1,3"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="136" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_08"/>
   <property name="corners" value="3,3,3,1"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="3"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="137" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_09"/>
   <property name="corners" value="1,3,3,1"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="138" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_10"/>
   <property name="corners" value="3,1,3,1"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="139" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_11"/>
   <property name="corners" value="1,1,3,1"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="140" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_12"/>
   <property name="corners" value="3,3,1,1"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="2"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="141" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_13"/>
   <property name="corners" value="1,3,1,1"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="142" type="trans_sand_water">
  <properties>
   <property name="name" value="sand_water_0f1_14"/>
   <property name="corners" value="3,1,1,1"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="sand_water"/>
   <property name="water_corners" type="int" value="1"/>
   <property name="solid" type="bool" value="false"/>
  </properties>
 </tile>
 <tile id="145" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_01"/>
   <property name="corners" value="4,1,1,1"/>
   <property name="bits" type="int" value="1"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="146" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_02"/>
   <property name="corners" value="1,4,1,1"/>
   <property name="bits" type="int" value="2"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="147" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_03"/>
   <property name="corners" value="4,4,1,1"/>
   <property name="bits" type="int" value="3"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="148" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_04"/>
   <property name="corners" value="1,1,4,1"/>
   <property name="bits" type="int" value="4"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="149" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_05"/>
   <property name="corners" value="4,1,4,1"/>
   <property name="bits" type="int" value="5"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="150" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_06"/>
   <property name="corners" value="1,4,4,1"/>
   <property name="bits" type="int" value="6"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="151" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_07"/>
   <property name="corners" value="4,4,4,1"/>
   <property name="bits" type="int" value="7"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="152" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_08"/>
   <property name="corners" value="1,1,1,4"/>
   <property name="bits" type="int" value="8"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="153" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_09"/>
   <property name="corners" value="4,1,1,4"/>
   <property name="bits" type="int" value="9"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="154" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_10"/>
   <property name="corners" value="1,4,1,4"/>
   <property name="bits" type="int" value="10"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="155" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_11"/>
   <property name="corners" value="4,4,1,4"/>
   <property name="bits" type="int" value="11"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="156" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_12"/>
   <property name="corners" value="1,1,4,4"/>
   <property name="bits" type="int" value="12"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="157" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_13"/>
   <property name="corners" value="4,1,4,4"/>
   <property name="bits" type="int" value="13"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="158" type="trans_sand_dune">
  <properties>
   <property name="name" value="sand_dune_0_14"/>
   <property name="corners" value="1,4,4,4"/>
   <property name="bits" type="int" value="14"/>
   <property name="pair" value="sand_dune"/>
  </properties>
 </tile>
 <tile id="161" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_01"/>
   <property name="corners" value="1,0,0,0"/>
   <property name="bits" type="int" value="1"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="162" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_02"/>
   <property name="corners" value="0,1,0,0"/>
   <property name="bits" type="int" value="2"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="163" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_03"/>
   <property name="corners" value="1,1,0,0"/>
   <property name="bits" type="int" value="3"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="164" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_04"/>
   <property name="corners" value="0,0,1,0"/>
   <property name="bits" type="int" value="4"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="165" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_05"/>
   <property name="corners" value="1,0,1,0"/>
   <property name="bits" type="int" value="5"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="166" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_06"/>
   <property name="corners" value="0,1,1,0"/>
   <property name="bits" type="int" value="6"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="167" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_07"/>
   <property name="corners" value="1,1,1,0"/>
   <property name="bits" type="int" value="7"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="168" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_08"/>
   <property name="corners" value="0,0,0,1"/>
   <property name="bits" type="int" value="8"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="169" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_09"/>
   <property name="corners" value="1,0,0,1"/>
   <property name="bits" type="int" value="9"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="170" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_10"/>
   <property name="corners" value="0,1,0,1"/>
   <property name="bits" type="int" value="10"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="171" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_11"/>
   <property name="corners" value="1,1,0,1"/>
   <property name="bits" type="int" value="11"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="172" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_12"/>
   <property name="corners" value="0,0,1,1"/>
   <property name="bits" type="int" value="12"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="173" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_13"/>
   <property name="corners" value="1,0,1,1"/>
   <property name="bits" type="int" value="13"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="174" type="trans_path_edge">
  <properties>
   <property name="name" value="path_edge_14"/>
   <property name="corners" value="0,1,1,1"/>
   <property name="bits" type="int" value="14"/>
   <property name="overlay" type="bool" value="true"/>
  </properties>
 </tile>
 <tile id="176" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_c"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="c"/>
  </properties>
 </tile>
 <tile id="177" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_n"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="n"/>
  </properties>
 </tile>
 <tile id="178" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_ne"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="ne"/>
  </properties>
 </tile>
 <tile id="179" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_e"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="e"/>
  </properties>
 </tile>
 <tile id="180" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_se"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="se"/>
  </properties>
 </tile>
 <tile id="181" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_s"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="s"/>
  </properties>
 </tile>
 <tile id="182" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_sw"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="sw"/>
  </properties>
 </tile>
 <tile id="183" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_w"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="w"/>
  </properties>
 </tile>
 <tile id="184" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_nw"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="nw"/>
  </properties>
 </tile>
 <tile id="185" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_in_ne"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="in_ne"/>
  </properties>
 </tile>
 <tile id="186" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_in_se"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="in_se"/>
  </properties>
 </tile>
 <tile id="187" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_in_sw"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="in_sw"/>
  </properties>
 </tile>
 <tile id="188" type="farm_edge">
  <properties>
   <property name="name" value="farm_dry_edge_in_nw"/>
   <property name="soil" value="dry"/>
   <property name="piece" value="in_nw"/>
  </properties>
 </tile>
 <tile id="192" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_c"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="c"/>
  </properties>
 </tile>
 <tile id="193" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_n"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="n"/>
  </properties>
 </tile>
 <tile id="194" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_ne"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="ne"/>
  </properties>
 </tile>
 <tile id="195" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_e"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="e"/>
  </properties>
 </tile>
 <tile id="196" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_se"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="se"/>
  </properties>
 </tile>
 <tile id="197" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_s"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="s"/>
  </properties>
 </tile>
 <tile id="198" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_sw"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="sw"/>
  </properties>
 </tile>
 <tile id="199" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_w"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="w"/>
  </properties>
 </tile>
 <tile id="200" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_nw"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="nw"/>
  </properties>
 </tile>
 <tile id="201" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_in_ne"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="in_ne"/>
  </properties>
 </tile>
 <tile id="202" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_in_se"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="in_se"/>
  </properties>
 </tile>
 <tile id="203" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_in_sw"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="in_sw"/>
  </properties>
 </tile>
 <tile id="204" type="farm_edge">
  <properties>
   <property name="name" value="farm_wet_edge_in_nw"/>
   <property name="soil" value="wet"/>
   <property name="piece" value="in_nw"/>
  </properties>
 </tile>
 <tile id="208" type="decor">
  <properties>
   <property name="name" value="rock_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="209" type="decor">
  <properties>
   <property name="name" value="rock_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="210" type="decor">
  <properties>
   <property name="name" value="rock_2"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="211" type="decor">
  <properties>
   <property name="name" value="rock_3"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="212" type="decor">
  <properties>
   <property name="name" value="rock_4"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="213" type="decor">
  <properties>
   <property name="name" value="pebbles_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="214" type="decor">
  <properties>
   <property name="name" value="pebbles_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="215" type="decor">
  <properties>
   <property name="name" value="pebbles_2"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="216" type="decor">
  <properties>
   <property name="name" value="pebbles_3"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="217" type="decor">
  <properties>
   <property name="name" value="cactus_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="218" type="decor">
  <properties>
   <property name="name" value="cactus_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="219" type="decor">
  <properties>
   <property name="name" value="cactus_2"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="220" type="decor">
  <properties>
   <property name="name" value="cactus_tall_top"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="221" type="decor">
  <properties>
   <property name="name" value="cactus_tall_bottom"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="222" type="decor">
  <properties>
   <property name="name" value="dry_tuft_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="223" type="decor">
  <properties>
   <property name="name" value="dry_tuft_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="224" type="decor">
  <properties>
   <property name="name" value="dry_tuft_2"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="225" type="decor">
  <properties>
   <property name="name" value="dry_tuft_3"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="226" type="decor">
  <properties>
   <property name="name" value="flower_pink"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="227" type="decor">
  <properties>
   <property name="name" value="flower_yellow"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="228" type="decor">
  <properties>
   <property name="name" value="flower_white"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="229" type="decor">
  <properties>
   <property name="name" value="flower_blue"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="230" type="decor">
  <properties>
   <property name="name" value="flower_orange"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="231" type="decor">
  <properties>
   <property name="name" value="flower_mixed"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="232" type="decor">
  <properties>
   <property name="name" value="clover_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="233" type="decor">
  <properties>
   <property name="name" value="clover_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="234" type="decor">
  <properties>
   <property name="name" value="shrub_0"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="235" type="decor">
  <properties>
   <property name="name" value="shrub_1"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="236" type="decor">
  <properties>
   <property name="name" value="shrub_2"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="237" type="decor">
  <properties>
   <property name="name" value="fence_h"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="238" type="decor">
  <properties>
   <property name="name" value="fence_v"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <tile id="239" type="decor">
  <properties>
   <property name="name" value="fence_post"/>
   <property name="layer" value="decor"/>
  </properties>
 </tile>
 <wangsets>
  <wangset name="terrain" type="corner" tile="16">
   <wangcolor name="sand" color="#f2c072" tile="0" probability="1"/>
   <wangcolor name="grass" color="#6f8430" tile="16" probability="1"/>
   <wangcolor name="water" color="#274a70" tile="36" probability="1"/>
   <wangcolor name="dune" color="#d4904a" tile="9" probability="1"/>
   <wangtile tileid="0" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="1" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="2" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="3" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="4" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="5" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="9" wangid="0,4,0,4,0,4,0,4"/>
   <wangtile tileid="10" wangid="0,4,0,4,0,4,0,4"/>
   <wangtile tileid="11" wangid="0,4,0,4,0,4,0,4"/>
   <wangtile tileid="12" wangid="0,4,0,4,0,4,0,4"/>
   <wangtile tileid="16" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="17" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="18" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="19" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="20" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="21" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="22" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="23" wangid="0,2,0,2,0,2,0,2"/>
   <wangtile tileid="36" wangid="0,3,0,3,0,3,0,3"/>
   <wangtile tileid="38" wangid="0,3,0,3,0,3,0,3"/>
   <wangtile tileid="49" wangid="0,1,0,1,0,1,0,2"/>
   <wangtile tileid="50" wangid="0,2,0,1,0,1,0,1"/>
   <wangtile tileid="51" wangid="0,2,0,1,0,1,0,2"/>
   <wangtile tileid="52" wangid="0,1,0,2,0,1,0,1"/>
   <wangtile tileid="53" wangid="0,1,0,2,0,1,0,2"/>
   <wangtile tileid="54" wangid="0,2,0,2,0,1,0,1"/>
   <wangtile tileid="55" wangid="0,2,0,2,0,1,0,2"/>
   <wangtile tileid="56" wangid="0,1,0,1,0,2,0,1"/>
   <wangtile tileid="57" wangid="0,1,0,1,0,2,0,2"/>
   <wangtile tileid="58" wangid="0,2,0,1,0,2,0,1"/>
   <wangtile tileid="59" wangid="0,2,0,1,0,2,0,2"/>
   <wangtile tileid="60" wangid="0,1,0,2,0,2,0,1"/>
   <wangtile tileid="61" wangid="0,1,0,2,0,2,0,2"/>
   <wangtile tileid="62" wangid="0,2,0,2,0,2,0,1"/>
   <wangtile tileid="65" wangid="0,1,0,1,0,1,0,2"/>
   <wangtile tileid="66" wangid="0,2,0,1,0,1,0,1"/>
   <wangtile tileid="67" wangid="0,2,0,1,0,1,0,2"/>
   <wangtile tileid="68" wangid="0,1,0,2,0,1,0,1"/>
   <wangtile tileid="69" wangid="0,1,0,2,0,1,0,2"/>
   <wangtile tileid="70" wangid="0,2,0,2,0,1,0,1"/>
   <wangtile tileid="71" wangid="0,2,0,2,0,1,0,2"/>
   <wangtile tileid="72" wangid="0,1,0,1,0,2,0,1"/>
   <wangtile tileid="73" wangid="0,1,0,1,0,2,0,2"/>
   <wangtile tileid="74" wangid="0,2,0,1,0,2,0,1"/>
   <wangtile tileid="75" wangid="0,2,0,1,0,2,0,2"/>
   <wangtile tileid="76" wangid="0,1,0,2,0,2,0,1"/>
   <wangtile tileid="77" wangid="0,1,0,2,0,2,0,2"/>
   <wangtile tileid="78" wangid="0,2,0,2,0,2,0,1"/>
   <wangtile tileid="81" wangid="0,3,0,3,0,3,0,2"/>
   <wangtile tileid="82" wangid="0,2,0,3,0,3,0,3"/>
   <wangtile tileid="83" wangid="0,2,0,3,0,3,0,2"/>
   <wangtile tileid="84" wangid="0,3,0,2,0,3,0,3"/>
   <wangtile tileid="85" wangid="0,3,0,2,0,3,0,2"/>
   <wangtile tileid="86" wangid="0,2,0,2,0,3,0,3"/>
   <wangtile tileid="87" wangid="0,2,0,2,0,3,0,2"/>
   <wangtile tileid="88" wangid="0,3,0,3,0,2,0,3"/>
   <wangtile tileid="89" wangid="0,3,0,3,0,2,0,2"/>
   <wangtile tileid="90" wangid="0,2,0,3,0,2,0,3"/>
   <wangtile tileid="91" wangid="0,2,0,3,0,2,0,2"/>
   <wangtile tileid="92" wangid="0,3,0,2,0,2,0,3"/>
   <wangtile tileid="93" wangid="0,3,0,2,0,2,0,2"/>
   <wangtile tileid="94" wangid="0,2,0,2,0,2,0,3"/>
   <wangtile tileid="113" wangid="0,3,0,3,0,3,0,1"/>
   <wangtile tileid="114" wangid="0,1,0,3,0,3,0,3"/>
   <wangtile tileid="115" wangid="0,1,0,3,0,3,0,1"/>
   <wangtile tileid="116" wangid="0,3,0,1,0,3,0,3"/>
   <wangtile tileid="117" wangid="0,3,0,1,0,3,0,1"/>
   <wangtile tileid="118" wangid="0,1,0,1,0,3,0,3"/>
   <wangtile tileid="119" wangid="0,1,0,1,0,3,0,1"/>
   <wangtile tileid="120" wangid="0,3,0,3,0,1,0,3"/>
   <wangtile tileid="121" wangid="0,3,0,3,0,1,0,1"/>
   <wangtile tileid="122" wangid="0,1,0,3,0,1,0,3"/>
   <wangtile tileid="123" wangid="0,1,0,3,0,1,0,1"/>
   <wangtile tileid="124" wangid="0,3,0,1,0,1,0,3"/>
   <wangtile tileid="125" wangid="0,3,0,1,0,1,0,1"/>
   <wangtile tileid="126" wangid="0,1,0,1,0,1,0,3"/>
   <wangtile tileid="145" wangid="0,1,0,1,0,1,0,4"/>
   <wangtile tileid="146" wangid="0,4,0,1,0,1,0,1"/>
   <wangtile tileid="147" wangid="0,4,0,1,0,1,0,4"/>
   <wangtile tileid="148" wangid="0,1,0,4,0,1,0,1"/>
   <wangtile tileid="149" wangid="0,1,0,4,0,1,0,4"/>
   <wangtile tileid="150" wangid="0,4,0,4,0,1,0,1"/>
   <wangtile tileid="151" wangid="0,4,0,4,0,1,0,4"/>
   <wangtile tileid="152" wangid="0,1,0,1,0,4,0,1"/>
   <wangtile tileid="153" wangid="0,1,0,1,0,4,0,4"/>
   <wangtile tileid="154" wangid="0,4,0,1,0,4,0,1"/>
   <wangtile tileid="155" wangid="0,4,0,1,0,4,0,4"/>
   <wangtile tileid="156" wangid="0,1,0,4,0,4,0,1"/>
   <wangtile tileid="157" wangid="0,1,0,4,0,4,0,4"/>
   <wangtile tileid="158" wangid="0,4,0,4,0,4,0,1"/>
  </wangset>
  <wangset name="path" type="corner" tile="24">
   <wangcolor name="dirt" color="#8c532f" tile="24" probability="1"/>
   <wangtile tileid="24" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="25" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="26" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="27" wangid="0,1,0,1,0,1,0,1"/>
   <wangtile tileid="161" wangid="0,0,0,0,0,0,0,1"/>
   <wangtile tileid="162" wangid="0,1,0,0,0,0,0,0"/>
   <wangtile tileid="163" wangid="0,1,0,0,0,0,0,1"/>
   <wangtile tileid="164" wangid="0,0,0,1,0,0,0,0"/>
   <wangtile tileid="165" wangid="0,0,0,1,0,0,0,1"/>
   <wangtile tileid="166" wangid="0,1,0,1,0,0,0,0"/>
   <wangtile tileid="167" wangid="0,1,0,1,0,0,0,1"/>
   <wangtile tileid="168" wangid="0,0,0,0,0,1,0,0"/>
   <wangtile tileid="169" wangid="0,0,0,0,0,1,0,1"/>
   <wangtile tileid="170" wangid="0,1,0,0,0,1,0,0"/>
   <wangtile tileid="171" wangid="0,1,0,0,0,1,0,1"/>
   <wangtile tileid="172" wangid="0,0,0,1,0,1,0,0"/>
   <wangtile tileid="173" wangid="0,0,0,1,0,1,0,1"/>
   <wangtile tileid="174" wangid="0,1,0,1,0,1,0,0"/>
  </wangset>
 </wangsets>
</tileset>

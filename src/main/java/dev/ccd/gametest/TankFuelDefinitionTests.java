package dev.ccd.gametest;

import com.google.gson.JsonParser;
import dev.ccd.compat.TankLiquidFuels;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ccd") @PrefixGameTestTemplate(false)
public class TankFuelDefinitionTests {
    @GameTest(template="empty") public static void liquidFuelRejectsNonBooleanHeatFlags(GameTestHelper h){
        var id=ResourceLocation.fromNamespaceAndPath("ccd","fuel_boolean_test");
        for(var value:java.util.List.of("1","0","\"true\"","null","[]","{}")){
            var json=JsonParser.parseString("{\"input\":{\"tag\":\"c:diesel\",\"amount\":100},\"burn_time\":2400,\"superheated\":"+value+"}").getAsJsonObject();
            boolean rejected=false;
            try{TankLiquidFuels.parse(id,json);}catch(IllegalArgumentException error){rejected=true;}
            h.assertTrue(rejected,"Invalid superheated flag accepted: "+value);
        }
        for(boolean hot:new boolean[]{false,true}){
            var json=JsonParser.parseString("{\"input\":{\"tag\":\"c:diesel\",\"amount\":100},\"burn_time\":2400,\"superheated\":"+hot+"}").getAsJsonObject();
            h.assertTrue(TankLiquidFuels.parse(id,json).hot()==hot,"Boolean heat flag changed");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void liquidFuelRejectsFractionalAndOverflowingNumbers(GameTestHelper h){
        var id=ResourceLocation.fromNamespaceAndPath("ccd","fuel_definition_test");
        for(var number:java.util.List.of("0.5","1.5","4294967297","1e100","\"100\"")){
            for(var field:java.util.List.of("amount","burn_time","priority")){
                String amount=field.equals("amount")?number:"100";
                String ticks=field.equals("burn_time")?number:"2400";
                String priority=field.equals("priority")?number:"0";
                var json=JsonParser.parseString("{\"input\":{\"tag\":\"c:diesel\",\"amount\":"+amount+"},\"burn_time\":"+ticks+",\"priority\":"+priority+"}").getAsJsonObject();
                boolean rejected=false;
                try{TankLiquidFuels.parse(id,json);}catch(IllegalArgumentException error){rejected=true;}
                h.assertTrue(rejected,"Invalid fuel number accepted: "+field+"="+number);
            }
        }
        var valid=TankLiquidFuels.parse(id,JsonParser.parseString("{\"input\":{\"tag\":\"c:diesel\",\"amount\":100},\"burn_time\":2400,\"priority\":-1}").getAsJsonObject());
        h.assertTrue(valid.amount()==100&&valid.ticks()==2400&&valid.priority()==-1,"Valid fuel values changed");h.succeed();
    }
}

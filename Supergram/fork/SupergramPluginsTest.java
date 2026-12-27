package org.telegram.messenger;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.JSONArray;
import org.json.JSONObject;
public class SupergramPluginsTest {
 private JSONObject rule(String type)throws Exception{return new JSONObject().put("type",type);}
 private JSONObject plugin(JSONArray rules)throws Exception{return new JSONObject().put("schema",1).put("id","test.valid").put("name","Test").put("rules",rules);}
 @Test public void commandAndSuffixChain()throws Exception{
  JSONArray rules=new JSONArray().put(rule("command").put("from",".hi").put("to","Привет!")).put(rule("suffix").put("text","\n— SG"));
  assertEquals("Привет!\n— SG",SupergramPlugins.apply(".hi",rules));
 }
 @Test public void commandDoesNotReplacePartOfMessage()throws Exception{assertEquals("say .hi",SupergramPlugins.apply("say .hi",new JSONArray().put(rule("command").put("from",".hi").put("to","Hi"))));}
 @Test public void replacementIsLiteral()throws Exception{assertEquals("a!",SupergramPlugins.apply("a.*",new JSONArray().put(rule("replace").put("from",".*").put("to","!"))));}
 @Test(expected=Exception.class) public void rejectsUnknownFormat()throws Exception{SupergramPlugins.parse(plugin(new JSONArray()).put("schema",2).toString());}
 @Test(expected=Exception.class) public void rejectsEmptyReplacementSearch()throws Exception{SupergramPlugins.parse(plugin(new JSONArray().put(rule("replace").put("from",""))).toString());}
 @Test(expected=Exception.class) public void rejectsOversizedOutput()throws Exception{String large=new String(new char[4096]).replace('\0','x');SupergramPlugins.apply(large,new JSONArray().put(rule("suffix").put("text","!")));}
 @Test(expected=Exception.class) public void rejectsExcessiveNesting()throws Exception{SupergramPlugins.parse("{\"schema\":1,\"id\":\"a\",\"name\":\"A\",\"rules\":[],\"extra\":[[[[[[[[[0]]]]]]]]]}");}
 @Test public void quotedBracesAreText()throws Exception{assertEquals("A",SupergramPlugins.parse(plugin(new JSONArray().put(rule("suffix").put("text","[[[{{{"))).put("name","A").toString()).getString("name"));}
 @Test(expected=Exception.class) public void rejectsOversizedVersion()throws Exception{SupergramPlugins.parse(plugin(new JSONArray()).put("version",new String(new char[100]).replace('\0','v')).toString());}
 private JSONObject cmd(String from,String to,String format)throws Exception{
  return rule("command_args").put("from",from).put("to",to).put("format",format);
 }
 @Test public void commandWithArgumentsIsLiteralAndUnicodeSafe()throws Exception{
  JSONArray rules=new JSONArray().put(cmd(".task","☐ {{args}}","plain"));
  assertEquals("☐ цена $3 и \\ 🚀",SupergramPlugins.apply(".task цена $3 и \\ 🚀",rules));
  assertEquals("☐ a\nb",SupergramPlugins.apply(".task   a\nb",rules));
  assertEquals(".tasks x",SupergramPlugins.apply(".tasks x",rules));
  assertEquals(".task",SupergramPlugins.apply(".task",rules));
  assertEquals(".task  ",SupergramPlugins.apply(".task  ",rules));
  assertEquals("x .task y",SupergramPlugins.apply("x .task y",rules));
 }
 @Test public void argumentFormattingDoesNotExecuteNestedCommands()throws Exception{
  JSONArray rules=new JSONArray().put(cmd(".lower","{{args}}","lowercase")).put(cmd(".upper","{{args}}","uppercase")).put(cmd(".tidy","{{args}}","spaces"));
  assertEquals(".upper привет",SupergramPlugins.apply(".lower .UPPER ПРИВЕТ",rules));
  assertEquals("ЁЖ",SupergramPlugins.apply(".upper ёж",rules));
  assertEquals("один два\nтри четыре",SupergramPlugins.apply(".tidy один   два\nтри\t четыре",rules));
 }
 @Test(expected=Exception.class) public void rejectsArgumentlessTemplate()throws Exception{
  SupergramPlugins.parse(plugin(new JSONArray().put(cmd(".say","x","plain"))).toString());
 }
 @Test(expected=Exception.class) public void rejectsUnlistedArgumentFormat()throws Exception{
  SupergramPlugins.parse(plugin(new JSONArray().put(cmd(".say","{{args}}","script"))).toString());
 }
 @Test(expected=Exception.class) public void rejectsNonTokenCommand()throws Exception{
  SupergramPlugins.parse(plugin(new JSONArray().put(cmd(".two words","{{args}}","plain"))).toString());
 }
 @Test(expected=Exception.class) public void boundsExpandedTemplatesBeforeAllocation()throws Exception{
  SupergramPlugins.apply(".test "+new String(new char[4090]).replace('\0','x'),new JSONArray().put(cmd(".test","{{args}}{{args}}","plain")));
 }
 @Test(expected=Exception.class) public void enforcesUtf8FileLimit()throws Exception{
  String large=new String(new char[22000]).replace('\0','界');
  SupergramPlugins.parse(plugin(new JSONArray()).put("extra",large).toString());
 }
 @Test public void rejectsNonJsonTokensAndIncompleteInput()throws Exception{
  String[] invalid={"{}]","[1]","{'name':'abc'}","{name:1}","{\"n\":1,}","{\"n\":[1,]}",
    "{/*comment*/}","{#comment\n}","{}//comment","{\"n\":\"unfinished}","{\"n\":[1}}",
    "{\"n\":01}","{\"n\":1e}","{} {}","{\"n\":\"a\nb\"}","{\"n\":\"\\x41\"}"};
  for(String sample:invalid){
   try{SupergramRuleJson.validate(sample);fail("accepted invalid JSON");} catch(Exception expected){}
  }
 }
 @Test public void allowsLiteralPunctuationInStringsAndStandardValues()throws Exception{
  SupergramRuleJson.validate("{\"s\": \"'// # [ ] { } \\\"{\", \"n\": -1025.0, \"a\": [true, false, null, {}]}");
 }
 @Test public void exactlyEightContainersAccepted()throws Exception{
  SupergramRuleJson.validate("{\"a\":[[[[[[[0]]]]]]]}");
  try {SupergramRuleJson.validate("{\"a\":[[[[[[[[0]]]]]]]]}");fail();} catch(Exception expected){}
 }
}

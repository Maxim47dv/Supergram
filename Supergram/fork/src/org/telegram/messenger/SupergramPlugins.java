package org.telegram.messenger;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Supergram v1 data plugins: no native code, network access, or background execution. */
public final class SupergramPlugins {
    private static SharedPreferences prefs(){return ApplicationLoader.applicationContext.getSharedPreferences("supergram_extra",0);}
    public static boolean option(String key){return prefs().getBoolean(key,false);}
    public static void option(String key,boolean value){prefs().edit().putBoolean(key,value).apply();}
    public static synchronized JSONArray list(){try{return new JSONArray(prefs().getString("plugins","[]"));}catch(Exception e){return new JSONArray();}}
    private static void save(JSONArray list){prefs().edit().putString("plugins",list.toString()).apply();}
    public static JSONObject parse(String raw)throws Exception {
        if(raw==null||raw.length()>65536||raw.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>65536)throw new Exception("Файл больше 64 КБ");
        SupergramRuleJson.validate(raw);
        JSONObject p=new JSONObject(raw);
        if(p.optInt("schema")!=1||!p.optString("id").matches("[a-zA-Z0-9._-]{1,64}")||p.optString("name").trim().isEmpty())throw new Exception("Нужен плагин Supergram v1 (.sgplugin). Python-файлы exteraGram не поддерживаются.");
        JSONArray rules=p.optJSONArray("rules");if(rules==null||rules.length()>16)throw new Exception("Нужно от 0 до 16 правил");
        for(int i=0;i<rules.length();i++){JSONObject r=rules.getJSONObject(i);String t=r.getString("type");
            if(!t.equals("prefix")&&!t.equals("suffix")&&!t.equals("replace")&&!t.equals("command")&&!t.equals("trim")&&!t.equals("uppercase")&&!t.equals("command_args"))throw new Exception("Неизвестный тип правила");
            if((t.equals("replace")||t.equals("command"))&&r.optString("from").isEmpty())throw new Exception("Не заполнено поле from");
            if(t.equals("command_args")){
                Object token=r.opt("from"), template=r.opt("to");
                if(!(token instanceof String)||!((String)token).matches("[.][a-zA-Z0-9_-]{1,32}"))
                    throw new Exception("Имя команды: точка и 1–32 латинских символа");
                if(!(template instanceof String)||!((String)template).contains("{{args}}"))
                    throw new Exception("В шаблоне команды нужен {{args}}");
                String f=r.optString("format","plain");
                if(!(f.equals("plain")||f.equals("lowercase")||f.equals("uppercase")||f.equals("spaces")))
                    throw new Exception("Неизвестный формат аргументов");
            }
            if(r.optString("text").length()>4096||r.optString("from").length()>4096||r.optString("to").length()>4096)throw new Exception("Слишком длинное правило");
        }
        if(p.optString("name").length()>80||p.optString("description").length()>1000||p.optString("version").length()>32)throw new Exception("Слишком длинное описание");
        return p;
    }
    public static synchronized void install(JSONObject p)throws Exception {JSONArray all=list();JSONArray next=new JSONArray();for(int i=0;i<all.length();i++)if(!all.getJSONObject(i).getString("id").equals(p.getString("id")))next.put(all.get(i));if(next.length()>=24)throw new Exception("Максимум 24 плагина");p.put("enabled",false);next.put(p);save(next);}
    public static synchronized void toggle(String id,boolean on){JSONArray a=list();try{for(int i=0;i<a.length();i++)if(a.getJSONObject(i).getString("id").equals(id))a.getJSONObject(i).put("enabled",on);save(a);}catch(Exception ignored){}}
    public static synchronized void remove(String id){JSONArray a=list(),b=new JSONArray();try{for(int i=0;i<a.length();i++)if(!a.getJSONObject(i).getString("id").equals(id))b.put(a.get(i));save(b);}catch(Exception ignored){}}

    private static final String TEXT_TOOLS = "{\"schema\":1,\"id\":\"supergram.textkit\",\"name\":\"Текстовые команды\",\"version\":\"1.0\",\"description\":\"Введите команду и текст через пробел: .task задача, .meet тема, .thanks имя, .lower текст, .upper текст, .tidy текст. Работает локально при отправке обычного сообщения.\",\"rules\":[{\"type\":\"command_args\",\"from\":\".task\",\"to\":\"☐ {{args}}\"},{\"type\":\"command_args\",\"from\":\".meet\",\"to\":\"Встреча: {{args}}\"},{\"type\":\"command_args\",\"from\":\".thanks\",\"to\":\"Спасибо, {{args}}!\"},{\"type\":\"command_args\",\"from\":\".lower\",\"to\":\"{{args}}\",\"format\":\"lowercase\"},{\"type\":\"command_args\",\"from\":\".upper\",\"to\":\"{{args}}\",\"format\":\"uppercase\"},{\"type\":\"command_args\",\"from\":\".tidy\",\"to\":\"{{args}}\",\"format\":\"spaces\"}]}";
    public static synchronized void seed(){
        // Do not reactivate, replace, or reinsert plugins a user already customized or removed.
        if(!prefs().getBoolean("textkit_seeded_019",false)){
            try {
                JSONArray installed=list();
                boolean found=false;
                for(int i=0;i<installed.length();i++) {
                    JSONObject entry=installed.optJSONObject(i);
                    if(entry!=null && "supergram.textkit".equals(entry.optString("id"))) found=true;
                }
                if(!found && installed.length()<24)install(parse(TEXT_TOOLS));
                prefs().edit().putBoolean("textkit_seeded_019",true).apply();
            } catch(Exception ignored) {}
        }
        if(prefs().getBoolean("seeded",false))return;try{
        install(parse("{\"schema\":1,\"id\":\"supergram.signature\",\"name\":\"Подпись Supergram\",\"version\":\"1.0\",\"description\":\"Добавляет подпись к исходящему тексту. Измените text в файле для своей подписи.\",\"rules\":[{\"type\":\"suffix\",\"text\":\"\\n— отправлено из Supergram\"}]}"));
        install(parse("{\"schema\":1,\"id\":\"supergram.commands\",\"name\":\"Быстрые ответы\",\"version\":\"1.0\",\"description\":\".hi → Привет!; .brb → Скоро вернусь.\",\"rules\":[{\"type\":\"command\",\"from\":\".hi\",\"to\":\"Привет!\"},{\"type\":\"command\",\"from\":\".brb\",\"to\":\"Скоро вернусь.\"}]}"));
        prefs().edit().putBoolean("seeded",true).apply();
    }catch(Exception ignored){}}
    public static String transform(String original){String text=original;if(text==null||text.isEmpty())return text;if(option("trim_text"))text=text.trim();
        if(!option("plugins_enabled"))return text;JSONArray all=list();for(int i=0;i<all.length();i++){try{JSONObject p=all.getJSONObject(i);if(!p.optBoolean("enabled"))continue;String candidate=apply(text,p.getJSONArray("rules"));if(candidate.isEmpty()||candidate.length()>4096)continue;text=candidate;}catch(Exception ignored){}}
        return text;
    }
    private static String boundedReplace(String text,String from,String to)throws Exception {
        if(from.isEmpty())throw new Exception("Пустой поисковый текст");
        // Bound expansion before allocation (repeated matches can otherwise multiply a long template).
        int at=0,index;
        long length=text.length();
        while((index=text.indexOf(from,at))>=0){
            length+=(long)to.length()-from.length();
            if(length>4096 && to.length()>from.length())throw new Exception("Результат слишком длинный");
            at=index+from.length();
        }
        return text.replace(from,to);
    }
    private static boolean separator(char c){return c==' '||c=='\t'||c=='\n'||c=='\r';}
    private static String withArgs(String text,JSONObject rule)throws Exception{
        String key=rule.getString("from");
        if(!text.startsWith(key)||text.length()<=key.length()||!separator(text.charAt(key.length())))return text;
        int start=key.length();
        while(start<text.length() && separator(text.charAt(start)))start++;
        if(start==text.length())return text;
        String args=text.substring(start);
        switch(rule.optString("format","plain")){
            case "lowercase":args=args.toLowerCase(java.util.Locale.ROOT);break;
            case "uppercase":args=args.toUpperCase(java.util.Locale.ROOT);break;
            case "spaces":args=args.replaceAll("[ \\t]+"," ");break; // preserve line breaks
            case "plain":break;
            default:throw new Exception("Неизвестный формат аргументов");
        }
        return boundedReplace(rule.getString("to"),"{{args}}",args);
    }
    public static String apply(String original,JSONArray rules)throws Exception {
        String result=original;
        boolean consumedArgs=false;
        for(int i=0;i<rules.length();i++){
            JSONObject r=rules.getJSONObject(i);
            switch(r.getString("type")){
                case "trim":result=result.trim();break;
                case "uppercase":result=result.toUpperCase(java.util.Locale.ROOT);break;
                case "prefix":result=r.optString("text")+result;break;
                case "suffix":result+=r.optString("text");break;
                case "replace":result=boundedReplace(result,r.getString("from"),r.optString("to"));break;
                case "command":if(result.equals(r.getString("from")))result=r.optString("to");break;
                case "command_args":
                    if(!consumedArgs){
                        String transformed=withArgs(result,r);
                        consumedArgs=transformed!=result; // no-match path returns its input object
                        result=transformed;
                    }
                    break;
            }
            if(result.length()>4096)throw new Exception("Результат слишком длинный");
        }
        return result;
    }
    public static String catalog(){return prefs().getString("catalog","https://t.me/exteraPlugins");}
    public static void catalog(String value){prefs().edit().putString("catalog",value).apply();}
    public static void pauseAll(){option("plugins_enabled",false);}
}

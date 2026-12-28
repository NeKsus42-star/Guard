package com.copyguard.root;

import java.io.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

final class ClipboardOps {
    private static final Pattern PACKAGE = Pattern.compile("[a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+");
    private static final Pattern MODE = Pattern.compile("(?m)^\\s*WRITE_CLIPBOARD:\\s*(allow|ignore|deny|default|foreground)(?:[;\\s]|$)");
    private static final Pattern UID = Pattern.compile("(?im)^\\s*Uid mode:");
    private final int user;
    ClipboardOps(int user) { if(user<0) throw new IllegalArgumentException(); this.user=user; }

    static String run(String command) throws Exception {
        Process p = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        Thread reader = new Thread(() -> {
            try(InputStream in=p.getInputStream()) {
                byte[] buf = new byte[2048];
                int n;
                while((n=in.read(buf))!=-1) {
                    if(data.size()<32768) data.write(buf,0,n);
                }
            } catch(IOException ignored) {}
        });
        reader.setDaemon(true);
        reader.start();
        try {
            if(!p.waitFor(45, TimeUnit.SECONDS)) throw new IOException("Root не ответил за 45 секунд");
            reader.join(2000);
            if(reader.isAlive()) throw new IOException("Не удалось прочитать ответ Root");
            String result=data.toString("UTF-8").trim();
            if(p.exitValue()!=0) throw new IOException(result.isEmpty()?"Ошибка Root ("+p.exitValue()+")":result);
            return result;
        } finally { if(p.isAlive()) p.destroyForcibly(); }
    }

    void checkRoot() throws Exception {
        String result=run("id -u");
        if(!"0".equals(result)) throw new IOException("Не получен доступ Root: "+result);
    }
    private String args(String pkg) {
        if(!PACKAGE.matcher(pkg).matches()) throw new IllegalArgumentException("Недопустимый пакет");
        return " --user "+user+" "+pkg+" WRITE_CLIPBOARD";
    }
    static String parse(String result) throws IOException {
        if(UID.matcher(result).find()) throw new IOException("Обнаружен общий режим UID. Не меняем его автоматически.");
        Matcher m=MODE.matcher(result);
        if(m.find()) return m.group(1);
        if(result.contains("No operations.") && !result.contains("Error") && !result.contains("Exception")) return "allow";
        throw new IOException("Неизвестный ответ AppOps: "+result);
    }
    String get(String pkg) throws Exception { return parse(run("cmd appops get"+args(pkg))); }
    void set(String pkg,String mode) throws Exception {
        if(!mode.matches("allow|ignore|deny|default|foreground")) throw new IllegalArgumentException();
        run("cmd appops set"+args(pkg)+" "+mode);
        String actual=get(pkg);
        if(!mode.equals(actual) && !("default".equals(mode)&&"allow".equals(actual))) {
            throw new IOException("Android не подтвердил изменение. Текущий режим: "+actual);
        }
    }
}

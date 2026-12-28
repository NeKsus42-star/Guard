package com.copyguard.root;
public final class ClipboardOpsTest {
  public static void main(String[] args) throws Exception {
    eq("allow", ClipboardOps.parse("No operations.\nDefault mode: allow"));
    eq("ignore",ClipboardOps.parse("WRITE_CLIPBOARD: ignore; rejectTime=+1s ago"));
    eq("allow",ClipboardOps.parse("WRITE_CLIPBOARD: allow; time=+2s ago"));
    eq("deny",ClipboardOps.parse("WRITE_CLIPBOARD: deny"));
    fail("Uid mode: WRITE_CLIPBOARD: allow\nWRITE_CLIPBOARD: ignore");
    fail("Error: Unknown operation string");
    fail("");
    System.out.println("7 parser tests passed");
  }
  static void eq(String a,String b){if(!a.equals(b)) throw new AssertionError(a+" != "+b);}
  static void fail(String s)throws Exception{try{ClipboardOps.parse(s);throw new AssertionError("Unexpected success");}catch(java.io.IOException expected){}}
}

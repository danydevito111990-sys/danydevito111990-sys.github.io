import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import java.util.regex.*;
class SignUi {
 public static void main(String[] args)throws Exception{
 byte[] html=Files.readAllBytes(Path.of(args[0]));
 Matcher m=Pattern.compile("name=\"app-version\" content=\"([0-9]+(?:\\.[0-9]+){1,3})\"").matcher(new String(html,StandardCharsets.UTF_8));if(!m.find())throw new IllegalArgumentException("No version");
 String v=m.group(1);int min=Integer.parseInt(args[2]);
 KeyStore ks=KeyStore.getInstance(new File(System.getenv("ALEX_SIGNING_FILE")),System.getenv("ALEX_STORE_PASSWORD").toCharArray());
 PrivateKey key=(PrivateKey)ks.getKey(System.getenv("ALEX_KEY_ALIAS"),System.getenv("ALEX_KEY_PASSWORD").toCharArray());
 Signature sig=Signature.getInstance(key.getAlgorithm().equalsIgnoreCase("RSA")?"SHA256withRSA":"SHA256withECDSA");sig.initSign(key);sig.update((min+"\n"+v+"\n").getBytes(StandardCharsets.UTF_8));sig.update(html);
 byte[] signed=sig.sign();sig.initVerify(ks.getCertificate(System.getenv("ALEX_KEY_ALIAS")));sig.update((min+"\n"+v+"\n").getBytes(StandardCharsets.UTF_8));sig.update(html);if(!sig.verify(signed))throw new SecurityException("Signature verification failed");
 String json="{\"version\":\""+v+"\",\"minNative\":"+min+",\"html\":\""+Base64.getEncoder().encodeToString(html)+"\",\"signature\":\""+Base64.getEncoder().encodeToString(signed)+"\"}";
 Files.writeString(Path.of(args[1]),json,StandardCharsets.UTF_8);
 }
}

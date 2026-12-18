public class AssetLoader {

  public static Map<String, Asset> loadAssets() {
    Map<String, Asset> assets = new HashMap<String, Asset>();
    Resources.File in = Resources.getFile("assets");

    if (in.isDirectory()) {
      for (Resources.File dir : in.getFiles()) {
        // print directoryName
        String dirName = dir.getName();
        Terminal.log(dirName);
        
        // print isDirectory
        Terminal.log(dir.isDirectory());

        for (Resources.File file : dir.getFiles()) {
          // print fileName
          String fileName = file.getName();
          Terminal.log(fileName);
          assets.put(dirName, Asset.fromFile(file));
        } 
      }
    }
    return assets;
  }
}

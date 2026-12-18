public class Asset {
  public String name;
  public String path;

  public Asset(String name, String path) {
    this.name = name;
    this.path = path;
  }

  public static Asset fromFile(Resources.File file) {
    return new Asset(file.getName(), file.getPath());
  } 
}
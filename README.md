# JpgTextGenerator

基于 Java Swing 的 JPG 文字图片生成器。程序运行后弹出窗口，用户输入文字并点击“保存”，即可生成 4:3 比例、白底黑字、文字居中的 JPG 图片。

## 功能特性

- 支持手动输入多行文字，保留手动换行。
- 第一行自动生成当前系统时间，格式为 `yyyy-MM-dd HH:mm:ss`。
- 第二行开始显示用户输入的文字。
- 图片长宽比为 4:3，白底黑字，上下左右留白。
- 时间行与正文均水平居中，整体垂直居中。
- 正文字号超出画布时自动等比缩小。
- 保存时默认选择桌面，默认文件名为时间戳格式。
- 保存成功并确认提示后自动关闭程序。
- 支持 Windows 7 及以上版本。

## 环境要求

- Windows 10 及以上构建：JDK 21
- Windows 7 兼容构建：JDK 17，推荐 BellSoft Liberica JDK 17 或 Azul Zulu JDK 17
- 打包工具：Launch4j
- 运行时裁剪：`jlink`

## 本地编译运行

在 `src` 目录下执行：

```powershell
javac -encoding UTF-8 Main.java
java -cp . Main
```

## 打包思路

1. 编译并生成 JAR：

```powershell
jar cfm JpgTextGenerator.jar manifest.txt .
```

2. 使用 `jlink` 裁剪运行时：

```powershell
jlink --add-modules java.desktop --output jre --strip-debug --no-header-files --no-man-pages
```

3. 使用 Launch4j 将 JAR 包装为 exe，并配置 Bundled JRE path 为 `jre`。

Windows 7 版本使用 JDK 17 生成 JAR 和 JRE；Windows 10 及以上版本使用 JDK 21。

## 注意事项

- 生成的图片默认保存到桌面。
- 如果输入文字过多，程序会自动缩小正文字号；缩到最小字号仍放不下时，文字可能被画布裁剪。

## 开源协议

本项目采用 [MIT License](LICENSE) 协议。
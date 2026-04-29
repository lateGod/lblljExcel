# build-exe.ps1 - 一键打包 Spring Boot + Vue 全栈应用为独立 exe
# 运行环境: Windows PowerShell + JDK 21 + Maven + Node.js

$ErrorActionPreference = "Stop"

# 项目根目录
$ProjectRoot = $PSScriptRoot
$FrontendDir = Join-Path $ProjectRoot "frontend"
$BackendDir = Join-Path $ProjectRoot "backend"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  lblljExcel 全栈应用打包脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 自动检测 fat-jar 文件名
$JarFile = Get-ChildItem -Path (Join-Path $BackendDir "target") -Filter "*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $JarFile) {
    $JarFileName = "auth-backend-0.0.1-SNAPSHOT.jar"
} else {
    $JarFileName = $JarFile.Name
}
Write-Host "检测到 jar 文件: $JarFileName" -ForegroundColor Gray

# 步骤 1: 构建前端
Write-Host "`n[1/5] 构建前端 Vue 项目..." -ForegroundColor Green
Set-Location $FrontendDir

if (-not (Test-Path "node_modules")) {
    Write-Host "正在安装前端依赖 (npm install)..." -ForegroundColor Yellow
    npm install
    if ($LASTEXITCODE -ne 0) {
        Write-Error "前端依赖安装失败"
        exit 1
    }
}

npm run build
if ($LASTEXITCODE -ne 0) {
    Write-Error "前端构建失败"
    exit 1
}
Write-Host "前端构建完成" -ForegroundColor Green

# 步骤 2: 复制前端产物到后端 static 目录
Write-Host "`n[2/5] 复制前端产物到后端 static 目录..." -ForegroundColor Green
$StaticDir = Join-Path $BackendDir "src/main/resources/static"
if (Test-Path $StaticDir) {
    Remove-Item $StaticDir -Recurse -Force
}
New-Item -ItemType Directory -Path $StaticDir -Force | Out-Null
Copy-Item -Path (Join-Path $FrontendDir "dist/*") -Destination $StaticDir -Recurse -Force
Write-Host "前端产物已复制到 $StaticDir" -ForegroundColor Green

# 步骤 3: 打包后端
Write-Host "`n[3/5] 打包后端 Spring Boot jar..." -ForegroundColor Green
Set-Location $BackendDir
mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) {
    Write-Error "后端打包失败"
    exit 1
}
Write-Host "后端打包完成" -ForegroundColor Green

# 步骤 4: 创建自定义 JRE
Write-Host "`n[4/5] 创建自定义 JRE..." -ForegroundColor Green
$JreDir = Join-Path $BackendDir "target/custom-jre"
if (Test-Path $JreDir) {
    Remove-Item $JreDir -Recurse -Force
}

$modules = @(
    "java.base", "java.desktop", "java.instrument", "java.logging", "java.management",
    "java.naming", "java.net.http", "java.prefs", "java.security.jgss", "java.security.sasl", "java.sql",
    "java.xml", "java.xml.crypto",
    "jdk.crypto.ec", "jdk.httpserver", "jdk.management", "jdk.naming.dns",
    "jdk.net", "jdk.unsupported", "jdk.zipfs"
) -join ","

jlink `
    --add-modules $modules `
    --output $JreDir `
    --strip-debug `
    --no-man-pages `
    --no-header-files `
    --compress=zip-9

if ($LASTEXITCODE -ne 0) {
    Write-Error "自定义 JRE 创建失败"
    exit 1
}
Write-Host "自定义 JRE 创建完成" -ForegroundColor Green

# 步骤 5: jpackage 打包 exe
Write-Host "`n[5/5] jpackage 打包 exe..." -ForegroundColor Green
$InstallerDir = Join-Path $BackendDir "target/installer"
$AppImageDir = Join-Path $InstallerDir "auth-backend"
if (Test-Path $AppImageDir) {
    Remove-Item $AppImageDir -Recurse -Force
}

# 创建干净的输入目录，只放 fat-jar（避免打包整个 target 目录）
$JpackageInput = Join-Path $BackendDir "target/jpackage-input"
if (Test-Path $JpackageInput) {
    Remove-Item $JpackageInput -Recurse -Force
}
New-Item -ItemType Directory -Path $JpackageInput -Force | Out-Null
Copy-Item -Path (Join-Path $BackendDir "target/$JarFileName") -Destination $JpackageInput

jpackage `
    --type app-image `
    --name auth-backend `
    --app-version 0.0.1 `
    --input $JpackageInput `
    --main-jar $JarFileName `
    --main-class org.springframework.boot.loader.launch.JarLauncher `
    --runtime-image $JreDir `
    --dest $InstallerDir `
    --win-console

if ($LASTEXITCODE -ne 0) {
    Write-Error "jpackage 打包失败"
    exit 1
}

# 清理临时输入目录
Remove-Item $JpackageInput -Recurse -Force

# 完成
$ExePath = Join-Path $AppImageDir "auth-backend.exe"
Write-Host "`n========================================" -ForegroundColor Green
Write-Host "  打包完成！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host "产物目录: $AppImageDir" -ForegroundColor Cyan
Write-Host "可执行文件: $ExePath" -ForegroundColor Cyan
Write-Host "`n使用方式:" -ForegroundColor White
Write-Host "  1. 复制 $AppImageDir 文件夹到目标电脑" -ForegroundColor White
Write-Host "  2. 双击运行 auth-backend.exe" -ForegroundColor White
Write-Host "  3. 浏览器访问 http://localhost:8080" -ForegroundColor White
Write-Host "  4. 关闭控制台窗口即可停止服务" -ForegroundColor White

Set-Location $ProjectRoot

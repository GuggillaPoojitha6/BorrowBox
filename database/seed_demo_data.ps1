<#
.SYNOPSIS
  Seeds prioritized categories, local demo Borrower/Owner accounts, and 16 realistic
  Hyderabad demo rental products into BorrowBox using ONLY the existing backend REST APIs.

.USAGE
  Start MySQL 8 and the Spring Boot backend on http://localhost:8080, then run:
  powershell -ExecutionPolicy Bypass -File .\database\seed_demo_data.ps1
#>

param(
  [string]$ApiBase = "http://localhost:8080/api",
  [string]$AdminEmail = "admin@borrowbox.local",
  [string]$AdminPassword = "Admin@BorrowBox123"
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

function Invoke-ApiJson {
  param(
    [string]$Method,
    [string]$Path,
    [object]$Body = $null,
    [string]$Token = $null
  )
  $headers = @{ "Accept" = "application/json" }
  if ($Token) { $headers["Authorization"] = "Bearer $Token" }
  $params = @{
    Method = $Method
    Uri = "$ApiBase$Path"
    Headers = $headers
    ContentType = "application/json"
  }
  if ($Body -ne $null) {
    $params["Body"] = ($Body | ConvertTo-Json -Depth 6)
  }
  $res = Invoke-RestMethod @params
  return $res.data
}

function New-ProductPlaceholderPng {
  param(
    [string]$FilePath,
    [string]$Title,
    [string]$Category,
    [string]$PriceText
  )
  $bmp = New-Object System.Drawing.Bitmap 800, 600
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

  $bgBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(244, 250, 248))
  $mintBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(225, 245, 239))
  $accentBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(21, 157, 135))
  $navyBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(23, 43, 58))
  $mutedBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(104, 119, 128))
  $whiteBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::White)

  $g.FillRectangle($bgBrush, 0, 0, 800, 600)
  $g.FillEllipse($mintBrush, 480, -80, 400, 400)
  $g.FillEllipse($mintBrush, -90, 320, 320, 320)

  $g.FillRectangle($whiteBrush, 56, 70, 688, 460)
  $g.FillRectangle($accentBrush, 56, 70, 688, 12)

  $catFont = New-Object System.Drawing.Font("Segoe UI", 16, [System.Drawing.FontStyle]::Bold)
  $titleFont = New-Object System.Drawing.Font("Segoe UI", 28, [System.Drawing.FontStyle]::Bold)
  $priceFont = New-Object System.Drawing.Font("Segoe UI", 20, [System.Drawing.FontStyle]::Bold)
  $subFont = New-Object System.Drawing.Font("Segoe UI", 14, [System.Drawing.FontStyle]::Regular)

  $g.DrawString($Category.ToUpper(), $catFont, $accentBrush, 96, 120)
  $rect = New-Object System.Drawing.RectangleF(96, 175, 608, 170)
  $g.DrawString($Title, $titleFont, $navyBrush, $rect)
  $g.DrawString($PriceText, $priceFont, $accentBrush, 96, 375)
  $g.DrawString("BorrowBox Hyderabad Local Rental • Manual Exchange", $subFont, $mutedBrush, 96, 445)

  $bmp.Save($FilePath, [System.Drawing.Imaging.ImageFormat]::Png)
  $g.Dispose()
  $bmp.Dispose()
}

function Upload-ProductImage {
  param(
    [long]$ProductId,
    [string]$FilePath,
    [string]$Token
  )
  $httpClient = New-Object System.Net.Http.HttpClient
  $httpClient.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", $Token)
  $content = New-Object System.Net.Http.MultipartFormDataContent
  $bytes = [System.IO.File]::ReadAllBytes($FilePath)
  $fileContent = New-Object System.Net.Http.ByteArrayContent(,$bytes)
  $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse("image/png")
  $content.Add($fileContent, "images", [System.IO.Path]::GetFileName($FilePath))
  $resp = $httpClient.PostAsync("$ApiBase/products/$ProductId/images", $content).Result
  if (-not $resp.IsSuccessStatusCode) {
    $err = $resp.Content.ReadAsStringAsync().Result
    throw "Image upload failed for product ${ProductId}: $err"
  }
  $httpClient.Dispose()
}

Write-Host "1. Signing in as Admin ($AdminEmail)..." -ForegroundColor Cyan
$adminAuth = Invoke-ApiJson -Method "POST" -Path "/auth/admin/login" -Body @{
  email = $AdminEmail
  password = $AdminPassword
  rememberMe = $false
}
$adminToken = $adminAuth.token

Write-Host "2. Ensuring prioritized categories exist (no duplicates)..." -ForegroundColor Cyan
$existingCats = Invoke-ApiJson -Method "GET" -Path "/categories"
$catMap = @{}
foreach ($c in $existingCats) {
  $catMap[$c.categoryName.ToLower()] = $c.categoryId
}

$desiredCategories = @(
  @{ name = "Tools & Equipment"; desc = "Cordless drills, power tool kits, ladders, and DIY hardware"; icon = "wrench" },
  @{ name = "Electronics & Gadgets"; desc = "Laptops, 4K monitors, projectors, and smart work gear"; icon = "laptop" },
  @{ name = "Cameras & Photography"; desc = "DSLR cameras, mirrorless kits, tripods, and studio lighting"; icon = "camera" },
  @{ name = "Audio & Music"; desc = "Bluetooth party speakers, microphones, and audio gear"; icon = "music" },
  @{ name = "Sports & Fitness"; desc = "Adjustable dumbbells, cycles, and home fitness equipment"; icon = "dumbbell" },
  @{ name = "Outdoor & Travel"; desc = "Camping tents, trekking backpacks, and travel gear"; icon = "tent" },
  @{ name = "Party & Event Equipment"; desc = "Event LED lights, projectors, and gathering equipment"; icon = "party-popper" },
  @{ name = "Study & Office"; desc = "Laser printers, monitors, study desks, and ergonomic seating"; icon = "book-open" },
  @{ name = "Baby & Kids"; desc = "Foldable travel strollers, baby carriers, and kids gear"; icon = "baby" },
  @{ name = "Furniture & Home"; desc = "Sofas, dining tables, and home furnishings"; icon = "armchair" }
)

foreach ($dc in $desiredCategories) {
  $key = $dc.name.ToLower()
  if (-not $catMap.ContainsKey($key)) {
    $created = Invoke-ApiJson -Method "POST" -Path "/admin/categories" -Token $adminToken -Body @{
      categoryName = $dc.name
      description = $dc.desc
      icon = $dc.icon
      active = $true
    }
    $catMap[$key] = $created.categoryId
    Write-Host "   + Created category: $($dc.name) (ID: $($created.categoryId))"
  } else {
    Write-Host "   = Category exists: $($dc.name) (ID: $($catMap[$key]))"
  }
}

function Ensure-DemoUser {
  param([string]$Name, [string]$Email, [string]$Phone, [string]$Area, [string]$Password)
  try {
    $reg = Invoke-ApiJson -Method "POST" -Path "/auth/register" -Body @{
      fullName = $Name
      email = $Email
      mobileNumber = $Phone
      password = $Password
      confirmPassword = $Password
      acceptTerms = $true
      city = "Hyderabad"
      area = $Area
    }
    Write-Host "   + Registered demo user: $Email"
    return $reg.token
  } catch {
    $login = Invoke-ApiJson -Method "POST" -Path "/auth/login" -Body @{
      email = $Email
      password = $Password
      rememberMe = $false
    }
    Write-Host "   = Signed in existing demo user: $Email"
    return $login.token
  }
}

Write-Host "3. Provisioning Demo Owner & Demo Borrower accounts..." -ForegroundColor Cyan
$ownerToken = Ensure-DemoUser -Name "Rohan Sharma" -Email "owner.demo@borrowbox.local" -Phone "+91 9849012345" -Area "Madhapur" -Password "BorrowBox@Demo123"
$null = Ensure-DemoUser -Name "Ananya Reddy" -Email "borrower.demo@borrowbox.local" -Phone "+91 9849054321" -Area "Gachibowli" -Password "BorrowBox@Demo123"

Write-Host "4. Seeding realistic Hyderabad demo products..." -ForegroundColor Cyan
$existingOwnerListings = Invoke-ApiJson -Method "GET" -Path "/products/owner/my-listings?size=50" -Token $ownerToken
$existingTitles = @{}
foreach ($item in $existingOwnerListings.items) {
  $existingTitles[$item.title.ToLower()] = $true
}

$demoProducts = @(
  @{ title = "Bosch 18V Cordless Hammer Drill Kit"; cat = "Tools & Equipment"; desc = "Compact 18V brushless cordless drill with two batteries, charger, and masonry/wood bit set. Ideal for weekend home mounting and carpentry."; highlights = "2 Batteries included, Fast charger, 24-piece bit set"; rent = 220; dep = 1200; cond = "LIKE_NEW"; area = "Madhapur"; lat = 17.4483; lng = 78.3915 },
  @{ title = "Stanley 65-Piece Mechanics & Power Tool Kit"; cat = "Tools & Equipment"; desc = "Heavy-duty socket wrenches, pliers, screwdrivers, and electric rotary driver in a moulded carry case."; highlights = "Full 65-piece set, Rust-free chrome vanadium, Carry case"; rent = 260; dep = 1500; cond = "GOOD"; area = "Kukatpally"; lat = 17.4948; lng = 78.3996 },
  @{ title = "6-Step Heavy Duty Aluminium Folding Ladder"; cat = "Tools & Equipment"; desc = "Lightweight anti-skid 6-step aluminium ladder rated up to 150 kg for painting, ceiling lights, and maintenance."; highlights = "150 kg load rating, Anti-slip rubber feet, Folds flat"; rent = 140; dep = 700; cond = "GOOD"; area = "Kondapur"; lat = 17.4622; lng = 78.3568 },
  @{ title = "Canon EOS 200D II DSLR Camera + 18-55mm Lens"; cat = "Cameras & Photography"; desc = "24.1MP DSLR camera with Dual Pixel AF, 18-55mm STM kit lens, 64GB SD card, spare battery, and padded sling bag."; highlights = "64GB SD Card, 2 Batteries, Carry bag included"; rent = 650; dep = 4000; cond = "LIKE_NEW"; area = "Jubilee Hills"; lat = 17.4319; lng = 78.4071 },
  @{ title = "Manfrotto Compact Aluminium Camera Tripod"; cat = "Cameras & Photography"; desc = "Sturdy 5-section tripod with quick-release ball head and carry sleeve, supports DSLRs and smartphones up to 4 kg."; highlights = "Quick-release plate, Phone mount included, Lightweight"; rent = 150; dep = 800; cond = "LIKE_NEW"; area = "Banjara Hills"; lat = 17.4156; lng = 78.4347 },
  @{ title = "MacBook Pro 14 M2 (16GB / 512GB) Workstation"; cat = "Electronics & Gadgets"; desc = "Clean Apple M2 Pro workstation ideal for short-term sprints, hackathons, or video editing projects. Includes USB-C hub."; highlights = "16GB RAM, USB-C Multiport Hub, Sleeve included"; rent = 950; dep = 8000; cond = "LIKE_NEW"; area = "Gachibowli"; lat = 17.4401; lng = 78.3489 },
  @{ title = "LG 27-inch 4K UHD USB-C IPS Monitor"; cat = "Electronics & Gadgets"; desc = "Crisp 4K IPS display with 65W USB-C power delivery, HDMI cable, and height-adjustable stand for WFH setups."; highlights = "4K UHD IPS, USB-C + HDMI cables, Height adjustable"; rent = 320; dep = 2500; cond = "BRAND_NEW"; area = "HITEC City"; lat = 17.4435; lng = 78.3772 },
  @{ title = "Epson Full HD Home & Presentation Projector"; cat = "Electronics & Gadgets"; desc = "3300-lumen 1080p projector with HDMI input, remote, and 80-inch portable tripod screen option for movie nights or demos."; highlights = "1080p Full HD, HDMI cable included, Bright 3300 lumens"; rent = 550; dep = 3500; cond = "LIKE_NEW"; area = "Madhapur"; lat = 17.4483; lng = 78.3915 },
  @{ title = "JBL PartyBox 110 Portable Bluetooth Speaker"; cat = "Audio & Music"; desc = "160W powerful portable speaker with dynamic light ring, mic/guitar input, and 12-hour battery for house gatherings."; highlights = "160W Output, 12h Battery, Mic input ready"; rent = 450; dep = 2500; cond = "LIKE_NEW"; area = "Begumpet"; lat = 17.4447; lng = 78.4664 },
  @{ title = "Blue Yeti USB & Podcast Studio Microphone"; cat = "Audio & Music"; desc = "Multi-pattern condenser microphone with desk stand and pop filter for podcasts, voiceovers, and online interviews."; highlights = "Pop filter included, USB plug-and-play, Zero-latency monitoring"; rent = 210; dep = 1200; cond = "BRAND_NEW"; area = "Kondapur"; lat = 17.4622; lng = 78.3568 },
  @{ title = "Bowflex-Style Adjustable Dumbbell Pair (24 kg each)"; cat = "Sports & Fitness"; desc = "Space-saving dial-adjustable dumbbell pair (2.5 kg to 24 kg per hand) with tray for home strength training."; highlights = "2.5-24 kg per hand, Storage trays included, Clean grip"; rent = 240; dep = 1800; cond = "GOOD"; area = "Gachibowli"; lat = 17.4401; lng = 78.3489 },
  @{ title = "Quechua 4-Person Waterproof Camping Tent"; cat = "Outdoor & Travel"; desc = "Easy-pitch 4-person camping tent with rainfly, groundsheet, and 2 sleeping mats for weekend treks near Ananthagiri Hills."; highlights = "4-Person capacity, Rainfly & pegs, 2 Sleeping mats"; rent = 350; dep = 1500; cond = "LIKE_NEW"; area = "Secunderabad"; lat = 17.4399; lng = 78.4983 },
  @{ title = "RGB LED Par Lights & Tripod Stand Set (4 Lights)"; cat = "Party & Event Equipment"; desc = "Sound-reactive 4-light LED par bar on a collapsible tripod stand with wireless remote for birthdays and terrace events."; highlights = "4 RGBW LEDs, Sound-active mode, Wireless remote"; rent = 400; dep = 2000; cond = "LIKE_NEW"; area = "Jubilee Hills"; lat = 17.4319; lng = 78.4071 },
  @{ title = "HP LaserJet Pro Wi-Fi Monochrome Printer"; cat = "Study & Office"; desc = "Fast duplex wireless laser printer with fresh toner cartridge for exam prep, project reports, and home office tasks."; highlights = "Wi-Fi Direct, Auto-duplex, Fresh toner installed"; rent = 180; dep = 1200; cond = "GOOD"; area = "Ameerpet"; lat = 17.4375; lng = 78.4483 },
  @{ title = "Chicco Lightweight Foldable Baby Travel Stroller"; cat = "Baby & Kids"; desc = "One-hand fold travel stroller with 5-point harness, sun canopy, and storage basket — sanitized before every handover."; highlights = "Cabin-friendly fold, 5-point harness, Freshly sanitized"; rent = 190; dep = 1000; cond = "LIKE_NEW"; area = "Banjara Hills"; lat = 17.4156; lng = 78.4347 },
  @{ title = "Ergonomic Mesh High-Back Study & Work Chair"; cat = "Furniture & Home"; desc = "Breathable mesh task chair with adjustable lumbar support and armrests for comfortable work-from-home days."; highlights = "Lumbar support, Tilt lock, Smooth caster wheels"; rent = 130; dep = 800; cond = "GOOD"; area = "Madhapur"; lat = 17.4483; lng = 78.3915 }
)

$tempDir = Join-Path $env:TEMP "borrowbox-seed-imgs"
New-Item -ItemType Directory -Force -Path $tempDir | Out-Null

$createdCount = 0
foreach ($p in $demoProducts) {
  if ($existingTitles.ContainsKey($p.title.ToLower())) {
    Write-Host "   = Skipping existing listing: $($p.title)"
    continue
  }
  $catId = $catMap[$p.cat.ToLower()]
  $created = Invoke-ApiJson -Method "POST" -Path "/products" -Token $ownerToken -Body @{
    title = $p.title
    categoryId = $catId
    description = $p.desc
    highlights = $p.highlights
    pricingPeriod = "DAY"
    dailyRent = $p.rent
    securityDeposit = $p.dep
    condition = $p.cond
    city = "Hyderabad"
    area = $p.area
    pickupAddress = "Near Main Road, $($p.area), Hyderabad"
    latitude = $p.lat
    longitude = $p.lng
    status = "ACTIVE"
  }

  $safeFile = ($p.title -replace '[^a-zA-Z0-9]+', '-').Trim('-').ToLower() + ".png"
  $imgPath = Join-Path $tempDir $safeFile
  New-ProductPlaceholderPng -FilePath $imgPath -Title $p.title -Category $p.cat -PriceText "Rs. $($p.rent) / day  |  Deposit: Rs. $($p.dep)"
  Upload-ProductImage -ProductId $created.productId -FilePath $imgPath -Token $ownerToken
  $createdCount++
  Write-Host "   + Created listing #$($created.productId): $($p.title) [$($p.area)]"
}

Write-Host "`nDone! Created $createdCount new Hyderabad demo listings." -ForegroundColor Green
Write-Host "See DEMO_ACCOUNTS.md for Borrower, Owner, and Admin login details." -ForegroundColor Green

"""Generate the two native Xcode targets with standard Xcode build settings. No packages to install."""
import hashlib, json, pathlib, plistlib, re
from pathlib import Path
root=Path(__file__).resolve().parents[1]
project=root/'PuffcoPlus.xcodeproj'
project.mkdir(exist_ok=True)
refs={}
def ref(key):return hashlib.sha1(key.encode()).hexdigest()[:24].upper()
def obj(key,isa,**kw):
    refs[ref(key)]={'isa':isa,**kw}
    return ref(key)
def plist(name,kind,extra):
    info=dict(CFBundleDisplayName=name,CFBundleName='$(PRODUCT_NAME)',CFBundleExecutable='$(EXECUTABLE_NAME)',CFBundleIdentifier='$(PRODUCT_BUNDLE_IDENTIFIER)',CFBundlePackageType=kind,CFBundleShortVersionString='$(MARKETING_VERSION)',CFBundleVersion='$(CURRENT_PROJECT_VERSION)',CFBundleInfoDictionaryVersion='6.0',CFBundleDevelopmentRegion='en',**extra)
    return plistlib.dumps(info)
(root/'App/Info.plist').write_bytes(plist('Puffco+','APPL',dict(
    NSBluetoothAlwaysUsageDescription='Connect to your selected Peak Pro to show device readings and handle your controls.',
    UIBackgroundModes=['bluetooth-central'],UILaunchScreen={},UISupportedInterfaceOrientations=['UIInterfaceOrientationPortrait'],
    CFBundleURLTypes=[dict(CFBundleURLName='PuffcoPlus',CFBundleURLSchemes=['puffcoplus'])],
    UIApplicationSceneManifest=dict(UIApplicationSupportsMultipleScenes=False),UIFileSharingEnabled=True,
    LSSupportsOpeningDocumentsInPlace=True,NSSupportsLiveActivities=True,LSRequiresIPhoneOS=True)))
(root/'Widgets/Info.plist').write_bytes(plist('Puffco+ Widgets','XPC!',dict(NSExtension=dict(NSExtensionPointIdentifier='com.apple.widgetkit-extension'))))
common=dict(CLANG_ENABLE_MODULES='YES',SWIFT_VERSION='5.0',IPHONEOS_DEPLOYMENT_TARGET='17.0',SDKROOT='iphoneos',SUPPORTED_PLATFORMS='iphoneos iphonesimulator',TARGETED_DEVICE_FAMILY='1',MARKETING_VERSION='0.23.0',CURRENT_PROJECT_VERSION='45',CODE_SIGN_STYLE='Automatic',SUPPORTS_MACCATALYST='NO',PUFFCO_BASE_ID='com.zeus.puffcoplus.phone')
def configs(name,settings):
    items=[]
    for key in ['Debug','Release']:
        s=dict(settings)
        if name=='base':
            s.update(SWIFT_OPTIMIZATION_LEVEL='-Onone' if key=='Debug' else '-O',DEBUG_INFORMATION_FORMAT='dwarf',SWIFT_ACTIVE_COMPILATION_CONDITIONS='DEBUG' if key=='Debug' else '')
        items.append(obj(name+key,'XCBuildConfiguration',name=key,buildSettings=s))
    return obj(name+'config','XCConfigurationList',buildConfigurations=items,defaultConfigurationIsVisible='0',defaultConfigurationName='Release')
products=[];children=[];targets=[]
for ext in [True,False]:
    n='PuffcoWidgets' if ext else 'PuffcoPlus';d='Widgets' if ext else 'App'
    f=n+('.appex' if ext else '.app')
    product=obj(n+'output','PBXFileReference',explicitFileType='wrapper.app-extension' if ext else 'wrapper.application',includeInIndex='0',path=f,sourceTree='BUILT_PRODUCTS_DIR')
    products.append(product)
    src=[];assets=[]
    for folder in (['Shared',d] if ext else ['Shared','Core',d]):
        for file in sorted((root/folder).glob('*.swift')):
            rel=str(file.relative_to(root))
            rid=obj(rel,'PBXFileReference',lastKnownFileType='sourcecode.swift',path=rel,sourceTree='<group>')
            if rid not in children:children.append(rid)
            src.append(obj(n+rel,'PBXBuildFile',fileRef=rid))
    if not ext:
        for path,t in [('Web','folder'),('Resources/Assets.xcassets','folder.assetcatalog')]:
            rid=obj(path,'PBXFileReference',lastKnownFileType=t,path=path,sourceTree='<group>');children.append(rid)
            assets.append(obj(n+path,'PBXBuildFile',fileRef=rid))
    phases=[obj(n+typ,'PBX'+typ+'BuildPhase',files=items,buildActionMask='2147483647',runOnlyForDeploymentPostprocessing='0') for typ,items in [('Sources',src),('Frameworks',[]),('Resources',assets)]]
    settings=dict(PRODUCT_NAME=n,PRODUCT_BUNDLE_IDENTIFIER='$(PUFFCO_BASE_ID)'+('.widgets' if ext else ''),INFOPLIST_FILE=d+'/Info.plist',GENERATE_INFOPLIST_FILE='NO',LD_RUNPATH_SEARCH_PATHS=['$(inherited)','@executable_path/Frameworks']+(['@executable_path/../../Frameworks'] if ext else []))
    dependencies=[]
    if ext:
        settings.update(SKIP_INSTALL='YES',APPLICATION_EXTENSION_API_ONLY='YES')
    else:
        settings.update(ASSETCATALOG_COMPILER_APPICON_NAME='AppIcon',ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES=['Pure','Thermal','SmokedGlass','Christmas','Spectrum'],ASSETCATALOG_COMPILER_INCLUDE_ALL_APPICON_ASSETS='YES')
        proxy=obj('proxy','PBXContainerItemProxy',containerPortal=ref('project'),proxyType='1',remoteGlobalIDString=targets[0],remoteInfo='PuffcoWidgets')
        dependencies=[obj('dependency','PBXTargetDependency',target=targets[0],targetProxy=proxy)]
        embed=obj('embed','PBXBuildFile',fileRef=products[0],settings={'ATTRIBUTES':['RemoveHeadersOnCopy']})
        phases.append(obj('copy','PBXCopyFilesBuildPhase',name='Embed App Extensions',dstPath='',dstSubfolderSpec='13',files=[embed],buildActionMask='2147483647',runOnlyForDeploymentPostprocessing='0'))
    targets.append(obj(n,'PBXNativeTarget',name=n,buildConfigurationList=configs(n,settings),buildPhases=phases,buildRules=[],dependencies=dependencies,productName=n,productReference=product,productType='com.apple.product-type.'+('app-extension' if ext else 'application')))
pr=obj('products','PBXGroup',children=products,name='Products',sourceTree='<group>')
group=obj('root','PBXGroup',children=children+[pr],sourceTree='<group>')
p=obj('project','PBXProject',attributes={'BuildIndependentTargetsInParallel':'YES','LastUpgradeCheck':'1640'},buildConfigurationList=configs('base',common),compatibilityVersion='Xcode 14.0',developmentRegion='en',hasScannedForEncodings='0',knownRegions=['en','Base'],mainGroup=group,productRefGroup=pr,projectDirPath='',projectRoot='',targets=targets[::-1])
def write(o):
    if isinstance(o,dict):return '{\n'+''.join(write(k)+' = '+write(v)+';\n' for k,v in o.items())+'}'
    if isinstance(o,list):return '('+''.join(write(v)+', ' for v in o)+')'
    return o if re.fullmatch('[a-zA-Z0-9_.]+',o) else json.dumps(o)
(project/'project.pbxproj').write_text('// !$*UTF8*$!\n'+write(dict(archiveVersion='1',classes={},objectVersion='56',objects=refs,rootObject=p))+'\n')
schemes=project/'xcshareddata/xcschemes';schemes.mkdir(parents=True,exist_ok=True)
app=f'<BuildableReference BuildableIdentifier="primary" BlueprintIdentifier="{targets[1]}" BuildableName="PuffcoPlus.app" BlueprintName="PuffcoPlus" ReferencedContainer="container:PuffcoPlus.xcodeproj"/>'
(schemes/'PuffcoPlus.xcscheme').write_text(f'''<?xml version="1.0" encoding="UTF-8"?>
<Scheme LastUpgradeVersion="1640" version="1.7">
<BuildAction parallelizeBuildables="YES" buildImplicitDependencies="YES"><BuildActionEntries><BuildActionEntry buildForTesting="YES" buildForRunning="YES" buildForProfiling="YES" buildForArchiving="YES" buildForAnalyzing="YES">{app}</BuildActionEntry></BuildActionEntries></BuildAction>
<TestAction buildConfiguration="Debug" shouldUseLaunchSchemeArgsEnv="YES"><Testables/></TestAction>
<LaunchAction buildConfiguration="Debug" selectedDebuggerIdentifier="Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier="Xcode.DebuggerFoundation.Launcher.LLDB" launchStyle="0" useCustomWorkingDirectory="NO" ignoresPersistentStateOnLaunch="NO" debugDocumentVersioning="YES" allowLocationSimulation="NO"><BuildableProductRunnable runnableDebuggingMode="0">{app}</BuildableProductRunnable></LaunchAction>
<ProfileAction buildConfiguration="Release" shouldUseLaunchSchemeArgsEnv="YES"><BuildableProductRunnable runnableDebuggingMode="0">{app}</BuildableProductRunnable></ProfileAction>
<AnalyzeAction buildConfiguration="Debug"/><ArchiveAction buildConfiguration="Release" revealArchiveInOrganizer="YES"/></Scheme>''')

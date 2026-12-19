if [[ ! -d aosp_key ]]; then
    echo "error:Directory integrity check failed, make sure the script works in project directory!"
    exit 1
fi

echo "check modifies is done, like: AndroidManifest ... 
		y continue
		n cancel
		g go to modify"
read -p "_:" choice
case "$choice" in
	"y" )
		echo "continued..."

		gradle assembleDebug

		ky="aosp_key"
		#echo $ky
		apksigner sign --key "$ky"/platform.pk8 --cert "$ky"/platform.x509.pem \
		    --out "./deviceManager_$(date +%Y%m%d_%H%M%S).apk" \
		    app/build/outputs/apk/debug/app-debug.apk
		rm -rf app/build/outputs/apk/debug/app-debug.apk
		ls
	;;
	"n" )
		echo "exited." && exit 0
	;;
	"g" )
		open -a Terminal "$PWD/app/src/main"
	;;
esac



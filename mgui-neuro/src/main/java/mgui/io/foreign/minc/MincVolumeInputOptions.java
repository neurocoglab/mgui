package mgui.io.foreign.minc;

import mgui.interfaces.shapes.volume.VolumeMetadata;
import mgui.io.domestic.shapes.VolumeInputOptions;

/*************************************************
 * Options for a MINC-2.0 file input operation.
 * 
 * @author typically
 * @version 1.0
 * @since 1.0
 *
 */
public class MincVolumeInputOptions extends VolumeInputOptions {

	public MincVolumeInputOptions(){
		
	}
	
	public MincVolumeInputOptions(VolumeMetadata metadata){
		super(metadata);
	}
	
	public boolean scale_slicewise = false; //true;			// Whether to scale by min/max vectors
	
	
}

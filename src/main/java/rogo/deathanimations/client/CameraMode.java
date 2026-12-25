package rogo.deathanimations.client;

/** Where your camera goes when you die. */
public enum CameraMode {
	FIRST_PERSON("First person"),
	PULL_BACK("Pull back"),
	FLY_UP("Fly up"),
	CIRCLE("Circle"),
	LOOK_AT_KILLER("Look at killer");

	public final String label;

	CameraMode(String label) {
		this.label = label;
	}
}

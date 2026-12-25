## PrepLedger Changelog

### v0.1.3

#### Features

- implemented very rough offline mode (for tech showcase demo)
- implemented basic functionality for "Prep Lists" screen
	- Prep Lists screen is broken up into creatable 'sections'
	- Each Section has 0 or more prep tasks
	- Tasks can be complete or incomplete, and count towards a fillable progress bar
	- Currently, Prep Lists are not persisted between sessions either locally or online
- added handling for CRUD functions while in offline mode
- added confirmation dialog while navigating away from recipe w/ unsaved changes
- added confirmation dialog when navigating away from settings page while unsaved settings exist
- added batch file for creating installer
- added "reveal password" option to login screen
- added CHANGELOG.md
- added "preferred ingredient units" setting & implementation

### Changes

- changed "Save Recipe" button behavior: after it is clicked, it is disabled until the "Save" task is finished so user cannot attempt to save multiple times
- added higher-contrast styling for keyboard-traversed elements
- changed position of & altered recipe search bar to have inline reset button
- added styling to indicate when comboboxes have been keyboard-traversed
- changed login mechanism to only allow one attempt until a result is returned
- fixed centering of cancel button in newrecipe view
- added confirmation dialog on export success
- added keyboard shortcuts for the following:
	- navigating away from editing, viewing recipes
	- saving changes while creating/editing recipe (ctl + s)
	- increasing scroll speed in recipe list (hold ctrl + scroll)

#### Bugfixes

- fixed mass of css-related warnings on initial startup
- added missing flag reset for unsaved changes on settings save btn click.
- fixed scrollbar distance from recipegridcards
- enforced maximum displayed recipe title length in recipeview to prevent ui interference
- fixed bug where user is warned about unsaved changes twice when adding new recipe
- fixed bug where user is prompted to discard unsaved changes when entering edit mode when no unsaved changes actually exist

### v0.1.2

- added search function
- basic styling, L&F of application finished
- confirmation dialogs for destructive actions
- changed ingredient layout in recipeview
- added usersession to keep track of user while logged in
- login, register screens & routing for those screens
- sessionhandler & authservice for backend communication
- backend communication for all needed HTTP methods
- added logout to settings page
- auto-backup
- dark theme
- small bugfixes
- code cleanup
- general javadoc

### v0.1.1

- added ingredient scaling
- small bugfixes

### v0.1.0

- basic application functionality (add, edit, delete, view recipes)
- import & export
- basic layout of application
- removed all legacy code from codebase
- added logging
- project structure follows maven guidelines

### v0.0.0

- macromise-era legacy code
- added README.md